package game

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"time"
	"unicode/utf8"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// notificationsKept is how long a notification stays in the list of the app.
	notificationsKept    = 30 * 24 * time.Hour
	notificationListSize = 50
	// The most letters a title and the text under it have.
	noticeTitleMax = 65
	noticeBodyMax  = 120

	// Students hear in the morning that work is due the next day. After the evening hour it
	// is too late to disturb anyone.
	classDueFromHour  = 9
	classDueUntilHour = 21
	runClassDue       = "class_due"
)

// The switches of the admin panel that turn the pushes of notifications off.
const (
	pushDuels   = "duels"
	pushFriends = "friends"
	pushClasses = "classes"
)

// The kinds of notifications. The app knows the same names.
const (
	noticeFriendRequest  = "friend_request"
	noticeFriendAccepted = "friend_accepted"
	noticeDuelInvite     = "duel_invite"
	noticeDuelAccepted   = "duel_accepted"
	noticeDuelDeclined   = "duel_declined"
	noticeDuelTurn       = "duel_turn"
	noticeDuelResult     = "duel_result"
	noticeClassJoined    = "class_joined"
	noticeClassWork      = "class_work"
	noticeClassNote      = "class_note"
	noticeClassDue       = "class_due"
	noticeClassRemoved   = "class_removed"

	// These three pick the words of a duel_result.
	noticeDuelWon  = "duel_won"
	noticeDuelLost = "duel_lost"
	noticeDuelDraw = "duel_draw"
)

// notice is a notification about to be written: the same words for each of its players.
type notice struct {
	to   []uuid.UUID
	kind string
	// actor is the player who caused it; nil when it comes from a class.
	actor *uuid.UUID
	ref   string
	// push is the switch that turns its push off, opens the screen a tap leads to.
	push, opens      string
	titleBn, titleEn string
	bodyBn, bodyEn   string
}

// notify writes a notification and leaves its push with the delivery worker. Call it with the
// queries of the transaction that makes the change it tells of. The same news from the same
// player replaces the older one, so asking and taking back does not fill the list.
func notify(ctx context.Context, q *store.Queries, now time.Time, n notice) error {
	if len(n.to) == 0 {
		return nil
	}
	if n.actor != nil {
		if err := withdrawNotice(ctx, q, n.kind, *n.actor, n.ref, n.to...); err != nil {
			return err
		}
	}
	params := store.NotifyParams{
		UserIds: n.to, Kind: n.kind, ActorID: n.actor, PushSwitch: n.push, Opens: n.opens, CreatedAt: now,
		TitleBn: n.titleBn, TitleEn: n.titleEn, BodyBn: cut(n.bodyBn, noticeBodyMax), BodyEn: cut(n.bodyEn, noticeBodyMax),
	}
	if n.ref != "" {
		params.Ref = &n.ref
	}
	if err := q.Notify(ctx, params); err != nil {
		return fmt.Errorf("save %s notification: %w", n.kind, err)
	}
	return nil
}

// withdrawNotice takes back what a player's action told others, with a push that has not left.
func withdrawNotice(ctx context.Context, q *store.Queries, kind string, actor uuid.UUID, ref string, from ...uuid.UUID) error {
	err := q.DeleteNotificationsOf(ctx, store.DeleteNotificationsOfParams{UserIds: from, Kind: kind, ActorID: actor, Ref: ref})
	if err != nil {
		return fmt.Errorf("take back %s notification: %w", kind, err)
	}
	return nil
}

// named puts a player's name into a title and cuts the name so the title fits.
func named(title, name string) string {
	room := noticeTitleMax - (utf8.RuneCountInString(title) - len("{n}"))
	return strings.Replace(title, "{n}", cut(name, room), 1)
}

func cut(text string, most int) string {
	runes := []rune(text)
	if len(runes) <= most {
		return text
	}
	return strings.TrimRight(string(runes[:most-1]), " ") + "…"
}

func friendNotice(kind string, actor uuid.UUID, name string, to uuid.UUID) notice {
	n := notice{to: []uuid.UUID{to}, kind: kind, actor: &actor, ref: actor.String(), push: pushFriends}
	if kind == noticeFriendRequest {
		n.opens = "friends"
		n.titleBn = named("{n} আপনার বন্ধু হতে চায়", name)
		n.titleEn = named("{n} wants to be your friend", name)
		return n
	}
	n.opens = "player/" + actor.String()
	n.titleBn = named("{n} এখন আপনার বন্ধু", name)
	n.titleEn = named("{n} is now your friend", name)
	return n
}

func duelNotice(kind string, actor uuid.UUID, name string, to uuid.UUID, code string) notice {
	n := notice{to: []uuid.UUID{to}, kind: kind, actor: &actor, ref: code, push: pushDuels, opens: "duel/" + code}
	switch kind {
	case noticeDuelInvite:
		n.titleBn, n.titleEn = "{n} আপনাকে ডুয়েলে ডেকেছে", "{n} challenged you to a duel"
		n.bodyBn, n.bodyEn = "৫টি প্রশ্ন, ২ মিনিট। খেলবেন?", "5 questions, 2 minutes. Will you play?"
	case noticeDuelAccepted:
		n.titleBn, n.titleEn = "{n} ডুয়েলে রাজি হয়েছে", "{n} accepted your duel"
		n.bodyBn, n.bodyEn = "এখন খেলে নিন, ২৪ ঘণ্টা সময় আছে।", "Play now, you have 24 hours."
	case noticeDuelDeclined:
		n.titleBn, n.titleEn = "{n} এখন ডুয়েল খেলতে পারছে না", "{n} can't play a duel right now"
	case noticeDuelTurn:
		n.titleBn, n.titleEn = "{n} খেলে ফেলেছে, এবার আপনার পালা", "{n} has played, now it's your turn"
	case noticeDuelWon:
		n.kind = noticeDuelResult
		n.titleBn, n.titleEn = "{n}-কে ডুয়েলে হারিয়ে দিয়েছেন!", "You beat {n} in the duel!"
	case noticeDuelLost:
		n.kind = noticeDuelResult
		n.titleBn, n.titleEn = "ডুয়েলে {n} জিতেছে", "{n} won the duel"
	case noticeDuelDraw:
		n.kind = noticeDuelResult
		n.titleBn, n.titleEn = "{n}-এর সঙ্গে ডুয়েল সমান সমান", "Your duel with {n} is a draw"
	}
	n.titleBn, n.titleEn = named(n.titleBn, name), named(n.titleEn, name)
	return n
}

// classNotice is news of a class for some of its people.
func classNotice(kind string, classID uuid.UUID, to []uuid.UUID) notice {
	id := classID.String()
	return notice{to: to, kind: kind, ref: id, push: pushClasses, opens: "class/" + id}
}

func classJoinedNotice(classID, teacherID, studentID uuid.UUID, name string) notice {
	n := classNotice(noticeClassJoined, classID, []uuid.UUID{teacherID})
	n.actor = &studentID
	n.titleBn = named("{n} আপনার ক্লাসে যোগ দিয়েছে", name)
	n.titleEn = named("{n} joined your class", name)
	return n
}

func classWorkNotice(classID uuid.UUID, className string, level int, to []uuid.UUID) notice {
	n := classNotice(noticeClassWork, classID, to)
	n.titleBn = "ক্লাসে নতুন কাজ: লেভেল " + bnDigits(level)
	n.titleEn = fmt.Sprintf("New class work: level %d", level)
	n.bodyBn, n.bodyEn = className, className
	return n
}

func classNoteNotice(classID uuid.UUID, note string, to []uuid.UUID) notice {
	n := classNotice(noticeClassNote, classID, to)
	n.titleBn, n.titleEn = "ক্লাসে নতুন নোটিশ", "New class notice"
	n.bodyBn, n.bodyEn = note, note
	return n
}

func classDueNotice(classID uuid.UUID, level int, to []uuid.UUID) notice {
	n := classNotice(noticeClassDue, classID, to)
	n.titleBn, n.titleEn = "কাল ক্লাসের কাজ জমার শেষ দিন", "Class work is due tomorrow"
	n.bodyBn, n.bodyEn = "লেভেল "+bnDigits(level), fmt.Sprintf("Level %d", level)
	return n
}

// classRemovedNotice has nothing to open: the player cannot see the class any more.
func classRemovedNotice(className string, to []uuid.UUID) notice {
	return notice{
		to: to, kind: noticeClassRemoved, push: pushClasses, opens: "home",
		titleBn: "আপনাকে ক্লাস থেকে সরানো হয়েছে", titleEn: "You were removed from the class",
		bodyBn: className, bodyEn: className,
	}
}

// Notification is one line of the list under the bell.
type Notification struct {
	ID               uuid.UUID
	Kind             string
	TitleBn, TitleEn string
	BodyBn, BodyEn   string
	// Actor is the player who caused it; nil when it comes from a class.
	Actor *NotificationActor
	Ref   *string
	// Actionable is true while the request or invitation waits for this player's answer.
	Actionable bool
	CreatedAt  time.Time
	Read       bool
}

type NotificationActor struct {
	UserID      uuid.UUID
	DisplayName string
	Avatar      *string
	Frame       *string
}

type NotificationList struct {
	Items  []Notification
	Unread int
}

// Notifications lists what happened to the player lately, the newest first.
func (s *Service) Notifications(ctx context.Context, userID uuid.UUID) (NotificationList, error) {
	q := store.New(s.db)
	now := s.now()
	since := now.Add(-notificationsKept)
	rows, err := q.ListNotifications(ctx, store.ListNotificationsParams{
		UserID: userID, Now: now, Since: since, MaxCount: notificationListSize,
	})
	if err != nil {
		return NotificationList{}, fmt.Errorf("list notifications: %w", err)
	}
	unread, err := q.CountUnreadNotifications(ctx, store.CountUnreadNotificationsParams{UserID: userID, Since: since})
	if err != nil {
		return NotificationList{}, fmt.Errorf("count unread notifications: %w", err)
	}
	list := NotificationList{Items: make([]Notification, 0, len(rows)), Unread: int(unread)}
	for _, r := range rows {
		item := Notification{
			ID: r.ID, Kind: r.Kind, TitleBn: r.TitleBn, TitleEn: r.TitleEn, BodyBn: r.BodyBn, BodyEn: r.BodyEn,
			Ref: r.Ref, Actionable: r.Actionable, CreatedAt: r.CreatedAt, Read: r.Read,
		}
		if r.ActorID != nil && r.ActorName != nil {
			item.Actor = &NotificationActor{UserID: *r.ActorID, DisplayName: *r.ActorName, Avatar: r.ActorAvatar, Frame: r.ActorFrame}
		}
		list.Items = append(list.Items, item)
	}
	return list, nil
}

// ReadNotifications marks everything in the player's list as read.
func (s *Service) ReadNotifications(ctx context.Context, userID uuid.UUID) error {
	if err := store.New(s.db).ReadNotifications(ctx, store.ReadNotificationsParams{UserID: userID, ReadAt: s.now()}); err != nil {
		return fmt.Errorf("mark notifications read: %w", err)
	}
	return nil
}

// RunNotifications does what no request does, until ctx is cancelled: it closes duels whose
// time ran out, reminds students of work that is due and clears away old notifications.
func (s *Service) RunNotifications(ctx context.Context, interval time.Duration) {
	ticker := time.NewTicker(interval)
	defer ticker.Stop()
	for {
		select {
		case <-ctx.Done():
			return
		case <-ticker.C:
			if err := s.TendNotifications(ctx); err != nil && ctx.Err() == nil {
				s.logger.ErrorContext(ctx, "notification round failed", "err", err)
			}
		}
	}
}

// TendNotifications is one round of RunNotifications. One part that fails does not stop the others.
func (s *Service) TendNotifications(ctx context.Context) error {
	duels := s.settleDueDuels(ctx)
	reminders := s.remindClasses(ctx)
	err := store.New(s.db).DeleteOldNotifications(ctx, s.now().Add(-notificationsKept))
	if err != nil {
		err = fmt.Errorf("delete old notifications: %w", err)
	}
	return errors.Join(duels, reminders, err)
}

// remindClasses tells the students who have not passed the work of their class, once, on the
// morning of the day before it is due.
func (s *Service) remindClasses(ctx context.Context) error {
	now := s.now()
	if hour := DhakaHour(now); hour < classDueFromHour || hour >= classDueUntilHour {
		return nil
	}
	today := dhakaDay(now)
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		claimed, err := q.ClaimPushRun(ctx, store.ClaimPushRunParams{Kind: runClassDue, Day: today})
		if err != nil {
			return fmt.Errorf("claim class reminder: %w", err)
		}
		if claimed == 0 {
			return nil
		}
		rows, err := q.ListClassWorkToRemind(ctx, today.AddDate(0, 0, 1))
		if err != nil {
			return fmt.Errorf("list class work due: %w", err)
		}
		// The rows of one work of one class follow each other.
		for next := 0; next < len(rows); {
			work := rows[next]
			var students []uuid.UUID
			for next < len(rows) && rows[next].ClassID == work.ClassID && rows[next].LevelNumber == work.LevelNumber {
				students = append(students, rows[next].UserID)
				next++
			}
			if err := notify(ctx, q, now, classDueNotice(work.ClassID, int(work.LevelNumber), students)); err != nil {
				return err
			}
		}
		return nil
	})
}
