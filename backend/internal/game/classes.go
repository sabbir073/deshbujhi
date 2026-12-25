package game

import (
	"context"
	"errors"
	"fmt"
	"sort"
	"strings"
	"time"
	"unicode/utf8"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	// MaxClassSize is how many students one class holds.
	MaxClassSize = 200
	// MaxClassesTaught is how many classes one teacher can run.
	MaxClassesTaught = 10
	// ClassWorkDays is how long a class has for a level the teacher sets
	// without naming a day.
	ClassWorkDays = 7

	classCodeLen       = 6
	classNameMin       = 2
	classNameMax       = 40
	classSchoolMax     = 60
	classNoteMax       = 200
	classMostMissed    = 4
	classCodeTries     = 5
	classMaxFirstWorks = 4
	// classWorkMaxAhead is the furthest day a teacher can set as the last day.
	classWorkMaxAhead = 90
	// allLevels is a level number no level reaches.
	allLevels = 1 << 20
)

var (
	ErrClassNotFound  = errors.New("class not found")
	ErrClassClosed    = errors.New("class does not take new students")
	ErrClassFull      = errors.New("class is full")
	ErrClassOwn       = errors.New("a teacher cannot join their own class")
	ErrAlreadyInClass = errors.New("player is already a student of a class")
	ErrClassLimit     = errors.New("teacher runs as many classes as allowed")
	ErrInvalidClass   = errors.New("invalid class details")
	ErrNotClassOwner  = errors.New("only the teacher can do this")
	ErrNotInClass     = errors.New("player is not a student of this class")
)

// ClassCard is a class as a list or a preview shows it.
type ClassCard struct {
	ID            uuid.UUID
	Name          string
	School        string
	TeacherName   string
	TeacherAvatar *string
	Students      int
	// Code is only known to the teacher.
	Code string
}

// MyClasses are the classes a player has to do with.
type MyClasses struct {
	Teaching []ClassCard
	// Joined is the class the player is a student of.
	Joined *ClassCard
}

// ClassWork is the level a class works on.
type ClassWork struct {
	LevelNumber int
	TitleBn     string
	TitleEn     string
	DueOn       time.Time
	Rounds      int
	// RoundsPassed is how many rounds of the level the player who asks has passed.
	RoundsPassed int
	// StudentsPassed is how many students have passed the level. Teacher only.
	StudentsPassed int
}

// ClassStudent is one row of the class board or of the teacher's list.
type ClassStudent struct {
	Rank         int
	UserID       uuid.UUID
	DisplayName  string
	Avatar       *string
	WeekXP       int
	RoundsPassed int
}

// ClassMember is a person of a class as the list of its people shows them.
type ClassMember struct {
	UserID      uuid.UUID
	Username    string
	DisplayName string
	Avatar      *string
	Frame       *string
	Level       int
	Relation    Relation
}

// ClassMembers are the people of a class. The students are in the order of their names, so
// the list gives away no ranking the teacher has hidden.
type ClassMembers struct {
	Teacher ClassMember
	Members []ClassMember
}

// MissedQuestion is a question many students of a class got wrong.
type MissedQuestion struct {
	PromptBn     string
	PromptEn     *string
	WrongPercent int
}

// ClassRoom is a class as one of its students sees it.
type ClassRoom struct {
	ClassCard
	Note string
	Work *ClassWork
	// BoardShown is false when the teacher keeps the ranking to themselves;
	// the board then holds the player's own row only.
	BoardShown bool
	Board      []ClassStudent
}

// ClassReport is a class as its teacher sees it.
type ClassReport struct {
	ClassCard
	Note        string
	ShowBoard   bool
	JoiningOpen bool
	// PlayedThisWeek is how many students finished a round since Sunday.
	PlayedThisWeek int
	// AverageScore is the average number of right answers in those rounds.
	AverageScore float64
	Work         *ClassWork
	MostMissed   []MissedQuestion
	Students     []ClassStudent
}

// NewClass is what a teacher fills in to open a class.
type NewClass struct {
	Name      string
	School    string
	ShowBoard bool
	// Levels are the levels the class starts with, one a week.
	Levels []int
}

// ClassChange holds the settings a teacher changes; nil leaves one as it is.
type ClassChange struct {
	ShowBoard   *bool
	JoiningOpen *bool
	Note        *string
	// ResetCode gives the class a new code, so the old one stops working.
	ResetCode bool
}

// Classes lists the classes the player teaches and the one they study in.
func (s *Service) Classes(ctx context.Context, userID uuid.UUID) (MyClasses, error) {
	q := store.New(s.db)
	taught, err := q.ListClassesTaught(ctx, userID)
	if err != nil {
		return MyClasses{}, fmt.Errorf("list classes taught: %w", err)
	}
	mine := MyClasses{Teaching: make([]ClassCard, 0, len(taught))}
	for _, c := range taught {
		mine.Teaching = append(mine.Teaching, ClassCard{
			ID: c.ID, Name: c.Name, School: c.School, Students: int(c.Students), Code: c.Code,
		})
	}
	joined, err := q.GetClassJoined(ctx, userID)
	switch {
	case errors.Is(err, pgx.ErrNoRows):
	case err != nil:
		return MyClasses{}, fmt.Errorf("load class joined: %w", err)
	default:
		mine.Joined = &ClassCard{
			ID: joined.ID, Name: joined.Name, School: joined.School,
			TeacherName: joined.TeacherName, Students: int(joined.Students),
		}
	}
	return mine, nil
}

// ClassLevels lists the levels a teacher can give a class: every open one.
func (s *Service) ClassLevels(ctx context.Context) ([]DuelLevel, error) {
	rows, err := store.New(s.db).ListDuelLevels(ctx, allLevels)
	if err != nil {
		return nil, fmt.Errorf("list class levels: %w", err)
	}
	levels := make([]DuelLevel, 0, len(rows))
	for _, row := range rows {
		levels = append(levels, DuelLevel{Number: int(row.Number), TitleBn: row.TitleBn, TitleEn: row.TitleEn})
	}
	return levels, nil
}

// CreateClass opens a class and returns it with its code.
func (s *Service) CreateClass(ctx context.Context, userID uuid.UUID, in NewClass) (ClassCard, error) {
	name := strings.TrimSpace(in.Name)
	school := strings.TrimSpace(in.School)
	if n := utf8.RuneCountInString(name); n < classNameMin || n > classNameMax {
		return ClassCard{}, ErrInvalidClass
	}
	if utf8.RuneCountInString(school) > classSchoolMax || len(in.Levels) > classMaxFirstWorks {
		return ClassCard{}, ErrInvalidClass
	}
	levels := uniqueSorted(in.Levels)

	var card ClassCard
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		teacher, err := playerCard(ctx, q, userID)
		if err != nil {
			return err
		}
		taught, err := q.CountClassesTaught(ctx, userID)
		if err != nil {
			return fmt.Errorf("count classes taught: %w", err)
		}
		if taught >= MaxClassesTaught {
			return ErrClassLimit
		}
		if len(levels) > 0 {
			published, err := q.ListPublishedLevelNumbers(ctx, toInt32s(levels))
			if err != nil {
				return fmt.Errorf("check levels: %w", err)
			}
			if len(published) != len(levels) {
				return ErrInvalidClass
			}
		}

		now := s.now()
		code := ""
		for range classCodeTries {
			candidate, err := newClassCode()
			if err != nil {
				return err
			}
			inserted, err := q.InsertClass(ctx, store.InsertClassParams{
				Code: candidate, TeacherID: userID, Name: name, School: school, ShowBoard: in.ShowBoard, CreatedAt: now,
			})
			if err != nil {
				return fmt.Errorf("save class: %w", err)
			}
			if inserted == 1 {
				code = candidate
				break
			}
		}
		if code == "" {
			return errors.New("no free class code")
		}
		class, err := q.GetClassByCode(ctx, code)
		if err != nil {
			return fmt.Errorf("load new class: %w", err)
		}

		// The levels the class starts with follow one another, a week each.
		today := dhakaDay(now)
		for i, level := range levels {
			err := q.UpsertClassAssignment(ctx, store.UpsertClassAssignmentParams{
				ClassID: class.ID, LevelNumber: int32(level), DueOn: today.AddDate(0, 0, ClassWorkDays*(i+1)), CreatedAt: now,
			})
			if err != nil {
				return fmt.Errorf("save class work: %w", err)
			}
		}
		card = ClassCard{
			ID: class.ID, Name: name, School: school, Code: code,
			TeacherName: teacher.DisplayName, TeacherAvatar: teacher.Avatar,
		}
		return nil
	})
	return card, err
}

// ClassPreview shows the class behind a code, so a student can check it is
// the right one before joining.
func (s *Service) ClassPreview(ctx context.Context, code string) (ClassCard, error) {
	class, err := store.New(s.db).GetClassByCode(ctx, NormalizeClassCode(code))
	if errors.Is(err, pgx.ErrNoRows) {
		return ClassCard{}, ErrClassNotFound
	}
	if err != nil {
		return ClassCard{}, fmt.Errorf("load class by code: %w", err)
	}
	if !class.JoiningOpen {
		return ClassCard{}, ErrClassClosed
	}
	return ClassCard{
		ID: class.ID, Name: class.Name, School: class.School,
		TeacherName: class.TeacherName, TeacherAvatar: class.TeacherAvatar, Students: int(class.Students),
	}, nil
}

// JoinClass makes the player a student of the class behind a code.
func (s *Service) JoinClass(ctx context.Context, userID uuid.UUID, code string) (ClassCard, error) {
	var card ClassCard
	err := pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		found, err := q.GetClassByCode(ctx, NormalizeClassCode(code))
		if errors.Is(err, pgx.ErrNoRows) {
			return ErrClassNotFound
		}
		if err != nil {
			return fmt.Errorf("load class by code: %w", err)
		}
		if found.TeacherID == userID {
			return ErrClassOwn
		}
		if _, err := q.LockClass(ctx, found.ID); err != nil {
			return fmt.Errorf("lock class: %w", err)
		}
		// Read again under the lock: the size and the switch may have changed.
		class, err := q.GetClass(ctx, found.ID)
		if err != nil {
			return fmt.Errorf("load class: %w", err)
		}
		member, err := q.IsClassMember(ctx, store.IsClassMemberParams{ClassID: class.ID, UserID: userID})
		if err != nil {
			return fmt.Errorf("check class member: %w", err)
		}
		card = ClassCard{
			ID: class.ID, Name: class.Name, School: class.School,
			TeacherName: class.TeacherName, TeacherAvatar: class.TeacherAvatar, Students: int(class.Students),
		}
		if member {
			return nil
		}
		if !class.JoiningOpen {
			return ErrClassClosed
		}
		if class.Students >= MaxClassSize {
			return ErrClassFull
		}
		if err := q.LeaveHiddenClass(ctx, userID); err != nil {
			return fmt.Errorf("leave hidden class: %w", err)
		}
		inserted, err := q.InsertClassMember(ctx, store.InsertClassMemberParams{ClassID: class.ID, UserID: userID, JoinedAt: s.now()})
		if err != nil {
			return fmt.Errorf("join class: %w", err)
		}
		if inserted == 0 {
			return ErrAlreadyInClass
		}
		card.Students++
		blocks, err := q.GetBlocks(ctx, store.GetBlocksParams{UserID: userID, OtherID: class.TeacherID})
		if err != nil {
			return fmt.Errorf("load blocks: %w", err)
		}
		if blocks.ByMe || blocks.ByThem {
			return nil
		}
		student, err := playerCard(ctx, q, userID)
		if err != nil {
			return err
		}
		return notify(ctx, q, s.now(), classJoinedNotice(class.ID, class.TeacherID, userID, student.DisplayName))
	})
	return card, err
}

// ClassRoom returns a class for one of its students.
func (s *Service) ClassRoom(ctx context.Context, userID, classID uuid.UUID) (ClassRoom, error) {
	q := store.New(s.db)
	class, err := loadClass(ctx, q, classID)
	if err != nil {
		return ClassRoom{}, err
	}
	member, err := q.IsClassMember(ctx, store.IsClassMemberParams{ClassID: classID, UserID: userID})
	if err != nil {
		return ClassRoom{}, fmt.Errorf("check class member: %w", err)
	}
	if !member {
		return ClassRoom{}, ErrNotInClass
	}

	today := dhakaDay(s.now())
	room := ClassRoom{ClassCard: classCard(class), Note: class.Note, BoardShown: class.ShowBoard}
	room.Work, _, err = classWork(ctx, q, classID, userID, today)
	if err != nil {
		return ClassRoom{}, err
	}

	rows, err := q.ListClassBoard(ctx, store.ListClassBoardParams{ClassID: classID, WeekStart: weekStart(today)})
	if err != nil {
		return ClassRoom{}, fmt.Errorf("list class board: %w", err)
	}
	room.Board = make([]ClassStudent, 0, len(rows))
	for i, r := range rows {
		if !class.ShowBoard && r.UserID != userID {
			continue
		}
		room.Board = append(room.Board, ClassStudent{
			Rank: i + 1, UserID: r.UserID, DisplayName: r.DisplayName, Avatar: r.Avatar, WeekXP: int(r.Xp),
		})
	}
	return room, nil
}

// ClassMembers lists the people of a class for its teacher and its students.
func (s *Service) ClassMembers(ctx context.Context, userID, classID uuid.UUID) (ClassMembers, error) {
	q := store.New(s.db)
	class, err := loadClass(ctx, q, classID)
	if err != nil {
		return ClassMembers{}, err
	}
	teaches := class.TeacherID == userID
	if !teaches {
		member, err := q.IsClassMember(ctx, store.IsClassMemberParams{ClassID: classID, UserID: userID})
		if err != nil {
			return ClassMembers{}, fmt.Errorf("check class member: %w", err)
		}
		if !member {
			return ClassMembers{}, ErrNotInClass
		}
	}
	rows, err := q.ListClassPeople(ctx, store.ListClassPeopleParams{ClassID: classID, Viewer: userID})
	if err != nil {
		return ClassMembers{}, fmt.Errorf("list class members: %w", err)
	}
	people := ClassMembers{Members: make([]ClassMember, 0, len(rows))}
	for _, r := range rows {
		person := ClassMember{
			UserID: r.UserID, Username: r.Username, DisplayName: r.DisplayName, Avatar: r.Avatar, Frame: r.Frame,
			Level: int(r.CurrentLevel), Relation: RelationNone,
		}
		switch {
		case r.UserID == userID:
			person.Relation = RelationSelf
		case r.BlockedByMe:
			person.Relation = RelationBlocked
		case r.RequesterID == nil:
		case r.AcceptedAt != nil:
			person.Relation = RelationFriends
		case *r.RequesterID == userID:
			person.Relation = RelationRequested
		default:
			person.Relation = RelationIncoming
		}
		switch {
		case r.Teacher:
			people.Teacher = person
		case !teaches && (r.BlockedByMe || r.BlockedByThem):
			// Two students with a block between them do not see each other here either.
		default:
			people.Members = append(people.Members, person)
		}
	}
	return people, nil
}

// ClassReport returns a class for its teacher.
func (s *Service) ClassReport(ctx context.Context, userID, classID uuid.UUID) (ClassReport, error) {
	q := store.New(s.db)
	class, err := loadOwnClass(ctx, q, userID, classID)
	if err != nil {
		return ClassReport{}, err
	}
	now := s.now()
	today := dhakaDay(now)
	week := weekStart(today)

	report := ClassReport{
		ClassCard: classCard(class), Note: class.Note, ShowBoard: class.ShowBoard, JoiningOpen: class.JoiningOpen,
		MostMissed: []MissedQuestion{},
	}
	report.Code = class.Code

	// The Dhaka week began seven days before it ends.
	since := weekEnd(week).AddDate(0, 0, -7)
	played, err := q.GetClassWeek(ctx, store.GetClassWeekParams{ClassID: classID, Since: &since})
	if err != nil {
		return ClassReport{}, fmt.Errorf("load class week: %w", err)
	}
	report.PlayedThisWeek = int(played.Played)
	report.AverageScore = played.AverageScore

	work, levelID, err := classWork(ctx, q, classID, uuid.Nil, today)
	if err != nil {
		return ClassReport{}, err
	}
	report.Work = work
	if work != nil {
		passed, err := q.CountClassPassed(ctx, store.CountClassPassedParams{ClassID: classID, LevelID: levelID})
		if err != nil {
			return ClassReport{}, fmt.Errorf("count class passed: %w", err)
		}
		work.StudentsPassed = int(passed)

		missed, err := q.ListClassMostMissed(ctx, store.ListClassMostMissedParams{
			ClassID: classID, LevelID: &levelID, MaxRows: classMostMissed,
		})
		if err != nil {
			return ClassReport{}, fmt.Errorf("list most missed: %w", err)
		}
		for _, m := range missed {
			report.MostMissed = append(report.MostMissed, MissedQuestion{
				PromptBn: m.PromptBn, PromptEn: m.PromptEn, WrongPercent: percent(int(m.Wrong), int(m.Seen)),
			})
		}
	}

	students, err := q.ListClassStudents(ctx, store.ListClassStudentsParams{ClassID: classID, LevelID: levelID, WeekStart: week})
	if err != nil {
		return ClassReport{}, fmt.Errorf("list class students: %w", err)
	}
	report.Students = make([]ClassStudent, 0, len(students))
	for i, st := range students {
		report.Students = append(report.Students, ClassStudent{
			Rank: i + 1, UserID: st.UserID, DisplayName: st.DisplayName, Avatar: st.Avatar,
			WeekXP: int(st.WeekXp), RoundsPassed: int(st.RoundsPassed),
		})
	}
	return report, nil
}

// UpdateClass changes the settings of a class. Only its teacher can.
func (s *Service) UpdateClass(ctx context.Context, userID, classID uuid.UUID, change ClassChange) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		class, err := lockOwnClass(ctx, q, userID, classID)
		if err != nil {
			return err
		}
		update := store.UpdateClassParams{ID: classID, ShowBoard: class.ShowBoard, JoiningOpen: class.JoiningOpen, Note: class.Note}
		if change.ShowBoard != nil {
			update.ShowBoard = *change.ShowBoard
		}
		if change.JoiningOpen != nil {
			update.JoiningOpen = *change.JoiningOpen
		}
		if change.Note != nil {
			note := strings.TrimSpace(*change.Note)
			if utf8.RuneCountInString(note) > classNoteMax {
				return ErrInvalidClass
			}
			update.Note = note
		}
		if err := q.UpdateClass(ctx, update); err != nil {
			return fmt.Errorf("update class: %w", err)
		}
		if update.Note != "" && update.Note != class.Note {
			err := tellStudents(ctx, q, s.now(), classID, func(to []uuid.UUID) notice { return classNoteNotice(classID, update.Note, to) })
			if err != nil {
				return err
			}
		}
		if !change.ResetCode {
			return nil
		}
		for range classCodeTries {
			code, err := newClassCode()
			if err != nil {
				return err
			}
			changed, err := q.SetClassCode(ctx, store.SetClassCodeParams{ID: classID, Code: code})
			if err != nil {
				return fmt.Errorf("reset class code: %w", err)
			}
			if changed == 1 {
				return nil
			}
		}
		return errors.New("no free class code")
	})
}

// SetClassWork gives the class a level to work on until a day. A zero day
// means a week from today.
func (s *Service) SetClassWork(ctx context.Context, userID, classID uuid.UUID, level int, dueOn time.Time) error {
	now := s.now()
	today := dhakaDay(now)
	if dueOn.IsZero() {
		dueOn = today.AddDate(0, 0, ClassWorkDays)
	}
	dueOn = dateOnly(dueOn)
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		class, err := lockOwnClass(ctx, q, userID, classID)
		if err != nil {
			return err
		}
		if dueOn.Before(today) || dueOn.After(today.AddDate(0, 0, classWorkMaxAhead)) {
			return ErrInvalidClass
		}
		published, err := q.ListPublishedLevelNumbers(ctx, []int32{int32(level)})
		if err != nil {
			return fmt.Errorf("check level: %w", err)
		}
		if len(published) == 0 {
			return ErrInvalidClass
		}
		// The same work sent twice, after a slow answer for example, is no news.
		before, err := q.GetClassWorkDay(ctx, store.GetClassWorkDayParams{ClassID: classID, LevelNumber: int32(level)})
		if err == nil && sameDay(before, dueOn) {
			return nil
		}
		if err != nil && !errors.Is(err, pgx.ErrNoRows) {
			return fmt.Errorf("load class work: %w", err)
		}
		err = q.UpsertClassAssignment(ctx, store.UpsertClassAssignmentParams{
			ClassID: classID, LevelNumber: int32(level), DueOn: dueOn, CreatedAt: now,
		})
		if err != nil {
			return fmt.Errorf("save class work: %w", err)
		}
		return tellStudents(ctx, q, now, classID, func(to []uuid.UUID) notice { return classWorkNotice(classID, class.Name, level, to) })
	})
}

// tellStudents leaves a notification with every student of a class.
func tellStudents(ctx context.Context, q *store.Queries, now time.Time, classID uuid.UUID, about func(to []uuid.UUID) notice) error {
	students, err := q.ListClassStudentIDs(ctx, classID)
	if err != nil {
		return fmt.Errorf("list class students: %w", err)
	}
	return notify(ctx, q, now, about(students))
}

// LeaveClass takes the player out of a class they study in.
func (s *Service) LeaveClass(ctx context.Context, userID, classID uuid.UUID) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		return takeOutOfClass(ctx, store.New(tx), classID, userID)
	})
}

// takeOutOfClass ends a membership. What the class told the student goes too: they can no
// longer open the class it leads to.
func takeOutOfClass(ctx context.Context, q *store.Queries, classID, studentID uuid.UUID) error {
	removed, err := q.DeleteClassMember(ctx, store.DeleteClassMemberParams{ClassID: classID, UserID: studentID})
	if err != nil {
		return fmt.Errorf("take student out of class: %w", err)
	}
	if removed == 0 {
		return ErrNotInClass
	}
	if err := q.DeleteClassNotifications(ctx, store.DeleteClassNotificationsParams{Ref: classID.String(), UserID: &studentID}); err != nil {
		return fmt.Errorf("delete class notifications: %w", err)
	}
	return nil
}

// RemoveClassStudent lets the teacher take a student out of the class.
func (s *Service) RemoveClassStudent(ctx context.Context, userID, classID, studentID uuid.UUID) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		class, err := lockOwnClass(ctx, q, userID, classID)
		if err != nil {
			return err
		}
		if err := takeOutOfClass(ctx, q, classID, studentID); err != nil {
			return err
		}
		return notify(ctx, q, s.now(), classRemovedNotice(class.Name, []uuid.UUID{studentID}))
	})
}

// DeleteClass closes a class for good. Its students keep all they earned, and hear that they
// are no longer in it.
func (s *Service) DeleteClass(ctx context.Context, userID, classID uuid.UUID) error {
	return pgx.BeginFunc(ctx, s.db, func(tx pgx.Tx) error {
		q := store.New(tx)
		class, err := lockOwnClass(ctx, q, userID, classID)
		if err != nil {
			return err
		}
		err = tellStudents(ctx, q, s.now(), classID, func(to []uuid.UUID) notice { return classRemovedNotice(class.Name, to) })
		if err != nil {
			return err
		}
		if err := q.DeleteClassNotifications(ctx, store.DeleteClassNotificationsParams{Ref: classID.String()}); err != nil {
			return fmt.Errorf("delete class notifications: %w", err)
		}
		if err := q.DeleteClass(ctx, classID); err != nil {
			return fmt.Errorf("delete class: %w", err)
		}
		return nil
	})
}

// NormalizeClassCode turns a code as a person types it ("k7p 4q2") into the stored form.
func NormalizeClassCode(code string) string {
	code = strings.ToUpper(strings.NewReplacer("-", "", " ", "").Replace(strings.TrimSpace(code)))
	if len(code) != classCodeLen {
		return ""
	}
	return code
}

func loadClass(ctx context.Context, q *store.Queries, classID uuid.UUID) (store.GetClassRow, error) {
	class, err := q.GetClass(ctx, classID)
	if errors.Is(err, pgx.ErrNoRows) {
		return store.GetClassRow{}, ErrClassNotFound
	}
	if err != nil {
		return store.GetClassRow{}, fmt.Errorf("load class: %w", err)
	}
	return class, nil
}

// loadOwnClass loads a class for the player who teaches it.
func loadOwnClass(ctx context.Context, q *store.Queries, userID, classID uuid.UUID) (store.GetClassRow, error) {
	class, err := loadClass(ctx, q, classID)
	if err != nil {
		return store.GetClassRow{}, err
	}
	if class.TeacherID != userID {
		return store.GetClassRow{}, ErrNotClassOwner
	}
	return class, nil
}

// lockOwnClass is loadOwnClass for a change: two changes of a class run one after the other.
func lockOwnClass(ctx context.Context, q *store.Queries, userID, classID uuid.UUID) (store.GetClassRow, error) {
	if _, err := q.LockClass(ctx, classID); err != nil && !errors.Is(err, pgx.ErrNoRows) {
		return store.GetClassRow{}, fmt.Errorf("lock class: %w", err)
	}
	return loadOwnClass(ctx, q, userID, classID)
}

func classCard(class store.GetClassRow) ClassCard {
	return ClassCard{
		ID: class.ID, Name: class.Name, School: class.School,
		TeacherName: class.TeacherName, TeacherAvatar: class.TeacherAvatar, Students: int(class.Students),
	}
}

// classWork loads the work of a class and the id of its level. For a student
// it also counts the rounds they have passed; uuid.Nil skips that.
func classWork(ctx context.Context, q *store.Queries, classID, studentID uuid.UUID, today time.Time) (*ClassWork, int32, error) {
	row, err := q.GetClassAssignment(ctx, store.GetClassAssignmentParams{ClassID: classID, Today: today})
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, 0, nil
	}
	if err != nil {
		return nil, 0, fmt.Errorf("load class work: %w", err)
	}
	work := &ClassWork{
		LevelNumber: int(row.LevelNumber), TitleBn: row.TitleBn, TitleEn: row.TitleEn,
		DueOn: row.DueOn, Rounds: int(row.Rounds),
	}
	if studentID != uuid.Nil {
		passed, err := q.CountRoundsPassed(ctx, store.CountRoundsPassedParams{UserID: studentID, LevelID: row.LevelID})
		if err != nil {
			return nil, 0, fmt.Errorf("count rounds passed: %w", err)
		}
		work.RoundsPassed = int(passed)
	}
	return work, row.LevelID, nil
}

func percent(part, whole int) int {
	if whole == 0 {
		return 0
	}
	return (part*100 + whole/2) / whole
}

func uniqueSorted(numbers []int) []int {
	seen := make(map[int]bool, len(numbers))
	out := make([]int, 0, len(numbers))
	for _, n := range numbers {
		if !seen[n] {
			seen[n] = true
			out = append(out, n)
		}
	}
	sort.Ints(out)
	return out
}

func toInt32s(numbers []int) []int32 {
	out := make([]int32, len(numbers))
	for i, n := range numbers {
		out[i] = int32(n)
	}
	return out
}

// newClassCode makes the code students type to join. It uses the letters and
// digits of a duel code, which leave out the ones that are easy to mix up.
func newClassCode() (string, error) {
	code, err := newDuelCode()
	if err != nil {
		return "", fmt.Errorf("make class code: %w", err)
	}
	return code[:classCodeLen], nil
}
