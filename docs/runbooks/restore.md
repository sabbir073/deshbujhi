# Backups and how to restore them

The `backup` service of `infra/compose.prod.yaml` makes one backup every night at 03:30 Bangladesh time
and keeps those of the last 14 days that have one. They lie in the Docker volume `deshbujhi_backups`,
one folder each, named by the time in Bangladesh:

```
2026-12-25_033000/db.dump         the database (pg_dump custom format), with the uploaded pictures in it
2026-12-25_033000/media.tar.gz    the media volume
2026-12-25_033000/SHA256SUMS      checksums of both
```

**What this does not cover.** The backups are on the same disk as the database, so they help against a
mistake or a bad update, not against losing the server. They do not hold `infra/.env` and
`infra/secrets/` (keep a copy of those somewhere safe), nor the error tracker. Between two nights
up to a day of play can be lost. `docker compose down -v` deletes the backups with everything else: never use `-v` here.

All commands run on the server, in the folder of the repository. This saves typing:

```sh
dc() { docker compose -f infra/compose.yaml -f infra/compose.prod.yaml -f infra/compose.one.yaml \
  -f infra/compose.shared.yaml --env-file infra/.env "$@"; }
```

## Looking after them

```sh
dc ps backup                                        # healthy, or unhealthy when the newest is over 26 hours old
dc logs --tail 20 backup                            # what happened, and why a backup failed
dc exec backup sh /opt/backup/backup.sh list        # all backups, oldest first
dc exec backup sh /opt/backup/backup.sh once        # make one now, such as before an update
```

A failed backup is tried again every 30 minutes. A backup leaves at least 2 GB of the disk free and
fails when it cannot. Old ones are removed only after a new good one.

## Choose a backup

```sh
B=2026-12-25_033000        # a name from the list
dc exec backup sh -c "cd $B && sha256sum -c SHA256SUMS"
```

## Try it out in a scratch container

Do this every three months. It touches nothing that is live.

```sh
docker run -d --name deshbujhi-restore-test --network none --memory 512m --cpus 1 \
  -e POSTGRES_USER=deshbujhi -e POSTGRES_DB=deshbujhi -e POSTGRES_PASSWORD=scratch \
  -v deshbujhi_backups:/backups:ro postgres:18-alpine
until docker exec deshbujhi-restore-test pg_isready -q -h 127.0.0.1 -U deshbujhi; do sleep 1; done
docker exec deshbujhi-restore-test pg_restore --exit-on-error -U deshbujhi -d deshbujhi /backups/$B/db.dump
docker exec deshbujhi-restore-test sh -c "mkdir /tmp/media && tar -xzf /backups/$B/media.tar.gz -C /tmp/media && find /tmp/media | head"
```

Count the rows of every table there and in the live database. Only tables people wrote to since the
backup may differ:

```sh
COUNT="SELECT table_name, (xpath('/row/n/text()', query_to_xml(format('SELECT count(*) AS n FROM %I.%I', table_schema, table_name), false, true, '')))[1] AS rows FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE' ORDER BY 1"
docker exec deshbujhi-restore-test psql -U deshbujhi -d deshbujhi -At -c "$COUNT" > /tmp/restored.txt
dc exec -T postgres psql -U deshbujhi -d deshbujhi -At -c "$COUNT" > /tmp/live.txt
diff /tmp/restored.txt /tmp/live.txt && echo the same
```

Remove the scratch container with its data, which holds personal data of players:

```sh
docker rm -f -v deshbujhi-restore-test
```

## Restore the live database

The backup goes into a new database next to the old one, and the two swap names at the end.
Nothing is overwritten, and going back is possible. The app is offline from step 1 to step 5.

```sh
# 1. Stop the API, so nobody writes.
dc stop api

# 2. If the database still works, save its present state first.
dc exec backup sh /opt/backup/backup.sh once

# 3. Restore into a new database. It must end without an error.
dc exec postgres createdb -U deshbujhi deshbujhi_restore
dc exec backup pg_restore --exit-on-error -d deshbujhi_restore $B/db.dump

# 4. Swap the names.
dc exec postgres psql -U deshbujhi -d postgres -v ON_ERROR_STOP=1 \
  -c "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname IN ('deshbujhi', 'deshbujhi_restore')" \
  -c "ALTER DATABASE deshbujhi RENAME TO deshbujhi_old" \
  -c "ALTER DATABASE deshbujhi_restore RENAME TO deshbujhi"

# 5. Start the API. It applies the database changes that are newer than the backup.
dc start api
dc ps api
```

Check the app and the admin panel. To go back, stop the API and swap the names the other way round.
When all is well, some days later, drop the old one. This cannot be undone:

```sh
dc exec postgres dropdb -U deshbujhi deshbujhi_old
```

If the API of today is the problem, check out the older version of the code before step 5: an old
database works with newer code, but not always the other way round.

## Restore the media volume

Only needed when files in it are lost; uploaded pictures live in the database. This writes the files of the backup
over those of the same name and leaves others alone.

```sh
docker run --rm --network none -v deshbujhi_backups:/backups:ro -v deshbujhi_media:/srv/media \
  postgres:18-alpine tar -xzf /backups/$B/media.tar.gz -C /srv/media
```

## Take a backup to another computer, or to a new server

```sh
# On the old server: one file, readable only by you. It holds personal data, so treat it as a secret.
(umask 077; docker run --rm --network none -v deshbujhi_backups:/backups:ro postgres:18-alpine \
  tar -cf - -C /backups $B > $B.tar)
```

On a new server, follow `docs/DEPLOY.md` up to the settings, with the saved `infra/.env`. Then, before starting the rest:

```sh
dc up -d --no-deps postgres backup      # the backup service complains about an empty database; that is fine
docker run -i --rm --network none -u postgres -v deshbujhi_backups:/backups postgres:18-alpine \
  tar -xf - -C /backups < $B.tar
```

Go on with "Restore the live database" from step 3, then "Restore the media volume", and start everything.

## A copy off the server

Not set up: the owner has to choose the storage first. The place for it is ready and switched off.
`infra/backup/offsite.sh.example` tells how to switch it on. Once on, a failed copy
turns the health check unhealthy, while the backup on the server stays good.
