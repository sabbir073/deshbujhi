#!/bin/sh
# Backups of the live server: the database and the media volume, once a night.
# Runs in the "backup" container of infra/compose.prod.yaml. How to restore: docs/runbooks/restore.md
#
#   backup.sh run      waits for BACKUP_TIME every night (what the container does)
#   backup.sh once     makes one backup now
#   backup.sh list     shows the finished backups, oldest first
#   backup.sh health   fails when the newest good backup is too old
#
# A backup is one folder, named by its time in Bangladesh:
#   2026-12-25_033000/db.dump         the database, pg_dump custom format
#   2026-12-25_033000/media.tar.gz    the media volume
#   2026-12-25_033000/SHA256SUMS      checksums of both
# It is written under a name starting with ".tmp-" and renamed when complete and checked,
# so a folder with a plain date is always a whole backup. Only ".tmp-" folders are ever deleted.
set -eu
umask 077

BACKUP_TIME=${BACKUP_TIME:-03:30}
BACKUP_KEEP_DAYS=${BACKUP_KEEP_DAYS:-14}
# Leave this much of the disk alone. The server is shared, and a full disk stops everybody on it.
BACKUP_MIN_FREE_MB=${BACKUP_MIN_FREE_MB:-2048}
BACKUP_OFFSITE_HOOK=${BACKUP_OFFSITE_HOOK:-}

MAX_AGE=$((26 * 3600))
# A new server has this long to make its very first backup.
FIRST_GRACE=$((2 * 3600))
RETRY_AFTER=1800

log() { echo "$(date '+%Y-%m-%d %H:%M:%S') $*"; }
fail() { log "FAILED: $*" >&2; exit 1; }

case $BACKUP_TIME in
	[01][0-9]:[0-5][0-9] | 2[0-3]:[0-5][0-9]) ;;
	*) fail "BACKUP_TIME must look like 03:30, not '$BACKUP_TIME'" ;;
esac
case $BACKUP_KEEP_DAYS in
	'' | 0* | *[!0-9]*) fail "BACKUP_KEEP_DAYS must be a number from 1, not '$BACKUP_KEEP_DAYS'" ;;
esac
case $BACKUP_MIN_FREE_MB in
	'' | *[!0-9]*) fail "BACKUP_MIN_FREE_MB must be a number, not '$BACKUP_MIN_FREE_MB'" ;;
esac

# The "backups" volume. Everything below works inside it.
cd /var/lib/postgresql

# Every finished backup, oldest first. The names sort by time.
sets() {
	for set in [0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]_[0-9][0-9][0-9][0-9][0-9][0-9]; do
		[ -d "$set" ] && echo "$set"
	done
	return 0
}

# Those that still have all their files.
good_sets() {
	sets | while read -r set; do
		if [ -s "$set/db.dump" ] && [ -s "$set/media.tar.gz" ] && [ -s "$set/SHA256SUMS" ]; then
			echo "$set"
		fi
	done
}

# When the newest good backup was made, in seconds; 0 when there is none.
newest_time() {
	newest=$(good_sets | tail -n 1)
	if [ -n "$newest" ]; then stat -c %Y "$newest/SHA256SUMS"; else echo 0; fi
}

# Unfinished and outdated folders.
clean() { rm -rf ./.tmp-*; }

# Keeps every backup of the newest BACKUP_KEEP_DAYS days that have a good one. Days are counted by
# the backups themselves, not by the calendar, so nothing goes away while no new ones are made.
prune() {
	oldest_kept=$(good_sets | cut -c 1-10 | sort -ru | head -n "$BACKUP_KEEP_DAYS" | tail -n 1)
	[ -n "$oldest_kept" ] || return 0
	sets | while read -r set; do
		if [ "$(echo "$set" | cut -c 1-10)" \< "$oldest_kept" ]; then
			log "removing old backup $set"
			mv "$set" ".tmp-old-$set"
		fi
	done
	clean
}

check_space() {
	free=$(df -Pk . | awk 'NR == 2 { print $4 }')
	last=$(good_sets | tail -n 1)
	size=0
	[ -z "$last" ] || size=$(du -sk "$last" | cut -f 1)
	need=$((BACKUP_MIN_FREE_MB * 1024 + size * 2))
	[ "$free" -ge "$need" ] || fail "only $((free / 1024)) MB free on the disk, $((need / 1024)) MB needed"
}

wait_for_database() {
	tries=0
	until pg_isready -q -t 5; do
		tries=$((tries + 1))
		[ "$tries" -lt 12 ] || fail "the database does not answer"
		sleep 5
	done
}

# Off-site copy, off unless BACKUP_OFFSITE_HOOK names a script. See infra/backup/offsite.sh.example.
# A failed copy does not spoil the local backup, but the health check reports it.
offsite() {
	[ -n "$BACKUP_OFFSITE_HOOK" ] || return 0
	if env -u PGPASSWORD timeout 7200 sh "$BACKUP_OFFSITE_HOOK" "$PWD/$1"; then
		rm -f .offsite-failed
		log "off-site copy of $1 done"
	else
		touch .offsite-failed
		fail "the off-site copy of $1; the local backup is fine"
	fi
}

once() {
	exec 9> .lock
	flock -n 9 || fail "another backup is running"
	# Left behind when an earlier run was cut off.
	clean
	check_space
	wait_for_database

	name=$(date '+%Y-%m-%d_%H%M%S')
	tmp=.tmp-$name
	mkdir "$tmp"
	trap clean EXIT
	log "backup $name started"

	timeout 7200 pg_dump --format=custom --lock-wait-timeout=60000 --file="$tmp/db.dump" \
		|| fail "pg_dump"
	# The list proves the file opens; reading it to the end proves nothing is cut off.
	pg_restore --list "$tmp/db.dump" > "$tmp/list" || fail "the dump cannot be read"
	grep -q ' TABLE DATA ' "$tmp/list" || fail "the dump holds no tables"
	pg_restore --file=/dev/null "$tmp/db.dump" || fail "the dump is damaged"
	rm "$tmp/list"

	tar -czf "$tmp/media.tar.gz" -C /srv/media . || fail "the copy of the media volume"
	tar -tzf "$tmp/media.tar.gz" > /dev/null || fail "the media copy cannot be read"

	(cd "$tmp" && sha256sum db.dump media.tar.gz > SHA256SUMS)
	sync
	mv "$tmp" "$name"
	log "backup $name done, $(du -sh "$name" | cut -f 1)"

	prune
	offsite "$name"
}

# The latest moment a nightly backup should have started. Bangladesh has no summer time.
last_due() {
	now=$(date +%s)
	hour=${BACKUP_TIME%:*}
	minute=${BACKUP_TIME#*:}
	since_midnight=$(date '+%H %M %S' | awk '{ print $1 * 3600 + $2 * 60 + $3 }')
	due=$((now - since_midnight + ${hour#0} * 3600 + ${minute#0} * 60))
	[ "$due" -le "$now" ] || due=$((due - 86400))
	echo "$due"
}

run() {
	[ -e .first-start ] || touch .first-start
	log "backing up every night at $BACKUP_TIME ($(date +%Z)), keeping $BACKUP_KEEP_DAYS days"
	# Asking "is one missing" also catches up after the server was off, and makes the first at once.
	while :; do
		if [ "$(newest_time)" -lt "$(last_due)" ]; then
			before=$(newest_time)
			sh "$0" once || true
			if [ "$(newest_time)" -le "$before" ]; then
				log "trying again in $((RETRY_AFTER / 60)) minutes"
				sleep "$RETRY_AFTER"
			fi
		fi
		sleep 30
	done
}

health() {
	now=$(date +%s)
	made=$(newest_time)
	if [ "$made" -eq 0 ]; then
		started=0
		[ ! -e .first-start ] || started=$(stat -c %Y .first-start)
		if [ $((now - started)) -le "$FIRST_GRACE" ]; then
			echo "no backup yet, just started"
			return 0
		fi
		echo "there is no good backup"
		return 1
	fi
	age=$((now - made))
	echo "newest good backup is $((age / 3600)) hours old"
	[ "$age" -le "$MAX_AGE" ] || return 1
	if [ -n "$BACKUP_OFFSITE_HOOK" ] && [ -e .offsite-failed ]; then
		echo "the last off-site copy failed"
		return 1
	fi
}

case ${1:-} in
	run) run ;;
	once) once ;;
	list) good_sets | while read -r set; do du -sh "$set"; done ;;
	health) health ;;
	*) echo "usage: backup.sh run|once|list|health" >&2; exit 2 ;;
esac
