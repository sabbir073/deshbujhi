package httpapi

import (
	"net/http"
	"time"

	"github.com/google/uuid"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) ListClasses(w http.ResponseWriter, r *http.Request) {
	mine, err := s.game.Classes(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list classes", err)
		return
	}
	out := MyClasses{Teaching: make([]ClassCard, 0, len(mine.Teaching)), MaxTeaching: game.MaxClassesTaught}
	for _, c := range mine.Teaching {
		out.Teaching = append(out.Teaching, toClassCard(c))
	}
	if mine.Joined != nil {
		joined := toClassCard(*mine.Joined)
		out.Joined = &joined
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) ListClassLevels(w http.ResponseWriter, r *http.Request) {
	levels, err := s.game.ClassLevels(r.Context())
	if err != nil {
		s.playError(w, r, "list class levels", err)
		return
	}
	out := ClassLevels{Levels: make([]DuelLevel, 0, len(levels))}
	for _, level := range levels {
		out.Levels = append(out.Levels, DuelLevel{Number: level.Number, TitleBn: level.TitleBn, TitleEn: level.TitleEn})
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) CreateClass(w http.ResponseWriter, r *http.Request) {
	id := identityFrom(r.Context())
	// A class has a teacher students and parents can name, so a guest cannot open one.
	if id.IsGuest {
		writeProblem(w, http.StatusForbidden, "sign_in_required", "")
		return
	}
	var req NewClass
	if !decodeJSON(w, r, &req) {
		return
	}
	in := game.NewClass{Name: req.Name, ShowBoard: true}
	if req.School != nil {
		in.School = *req.School
	}
	if req.ShowBoard != nil {
		in.ShowBoard = *req.ShowBoard
	}
	if req.Levels != nil {
		in.Levels = *req.Levels
	}
	card, err := s.game.CreateClass(r.Context(), id.UserID, in)
	if err != nil {
		s.playError(w, r, "create class", err)
		return
	}
	writeJSON(w, http.StatusCreated, toClassCard(card))
}

func (s *Server) PreviewClass(w http.ResponseWriter, r *http.Request, params PreviewClassParams) {
	card, err := s.game.ClassPreview(r.Context(), params.Code)
	if err != nil {
		s.playError(w, r, "preview class", err)
		return
	}
	writeJSON(w, http.StatusOK, toClassCard(card))
}

func (s *Server) JoinClass(w http.ResponseWriter, r *http.Request) {
	var req JoinClassRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	card, err := s.game.JoinClass(r.Context(), identityFrom(r.Context()).UserID, req.Code)
	if err != nil {
		s.playError(w, r, "join class", err)
		return
	}
	writeJSON(w, http.StatusOK, toClassCard(card))
}

func (s *Server) GetClass(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	room, err := s.game.ClassRoom(r.Context(), identityFrom(r.Context()).UserID, classId)
	if err != nil {
		s.playError(w, r, "load class", err)
		return
	}
	writeJSON(w, http.StatusOK, ClassRoom{
		Class:      toClassCard(room.ClassCard),
		Note:       room.Note,
		Work:       toClassWork(room.Work),
		BoardShown: room.BoardShown,
		Board:      toClassStudents(room.Board),
	})
}

func (s *Server) ListClassMembers(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	people, err := s.game.ClassMembers(r.Context(), identityFrom(r.Context()).UserID, classId)
	if err != nil {
		s.playError(w, r, "list class members", err)
		return
	}
	out := ClassMembers{Teacher: toClassMember(people.Teacher), Members: make([]ClassMember, 0, len(people.Members))}
	for _, member := range people.Members {
		out.Members = append(out.Members, toClassMember(member))
	}
	writeJSON(w, http.StatusOK, out)
}

func toClassMember(m game.ClassMember) ClassMember {
	return ClassMember{
		UserId: m.UserID, Username: m.Username, DisplayName: m.DisplayName, Avatar: m.Avatar, Frame: m.Frame,
		Level: m.Level, Relation: string(m.Relation),
	}
}

func (s *Server) GetClassProgress(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	report, err := s.game.ClassReport(r.Context(), identityFrom(r.Context()).UserID, classId)
	if err != nil {
		s.playError(w, r, "load class progress", err)
		return
	}
	missed := make([]MissedQuestion, 0, len(report.MostMissed))
	for _, m := range report.MostMissed {
		missed = append(missed, MissedQuestion{PromptBn: m.PromptBn, PromptEn: m.PromptEn, WrongPercent: m.WrongPercent})
	}
	writeJSON(w, http.StatusOK, ClassReport{
		Class:          toClassCard(report.ClassCard),
		Note:           report.Note,
		ShowBoard:      report.ShowBoard,
		JoiningOpen:    report.JoiningOpen,
		PlayedThisWeek: report.PlayedThisWeek,
		AverageScore:   float32(report.AverageScore),
		Work:           toClassWork(report.Work),
		MostMissed:     missed,
		Students:       toClassStudents(report.Students),
	})
}

func (s *Server) UpdateClass(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	var req ClassChange
	if !decodeJSON(w, r, &req) {
		return
	}
	change := game.ClassChange{
		ShowBoard:   req.ShowBoard,
		JoiningOpen: req.JoiningOpen,
		Note:        req.Note,
		ResetCode:   req.ResetCode != nil && *req.ResetCode,
	}
	if err := s.game.UpdateClass(r.Context(), identityFrom(r.Context()).UserID, classId, change); err != nil {
		s.playError(w, r, "update class", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) DeleteClass(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	if err := s.game.DeleteClass(r.Context(), identityFrom(r.Context()).UserID, classId); err != nil {
		s.playError(w, r, "delete class", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) SetClassWork(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	var req ClassWorkRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	var dueOn time.Time
	if req.DueOn != nil {
		day, err := time.Parse(dayLayout, *req.DueOn)
		if err != nil {
			writeProblem(w, http.StatusUnprocessableEntity, "invalid_class", "")
			return
		}
		dueOn = day
	}
	err := s.game.SetClassWork(r.Context(), identityFrom(r.Context()).UserID, classId, req.LevelNumber, dueOn)
	if err != nil {
		s.playError(w, r, "set class work", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) LeaveClass(w http.ResponseWriter, r *http.Request, classId uuid.UUID) {
	if err := s.game.LeaveClass(r.Context(), identityFrom(r.Context()).UserID, classId); err != nil {
		s.playError(w, r, "leave class", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (s *Server) RemoveClassStudent(w http.ResponseWriter, r *http.Request, classId uuid.UUID, userId uuid.UUID) {
	err := s.game.RemoveClassStudent(r.Context(), identityFrom(r.Context()).UserID, classId, userId)
	if err != nil {
		s.playError(w, r, "remove class student", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func toClassCard(c game.ClassCard) ClassCard {
	card := ClassCard{
		Id:            c.ID,
		Name:          c.Name,
		School:        c.School,
		TeacherName:   c.TeacherName,
		TeacherAvatar: c.TeacherAvatar,
		Students:      c.Students,
	}
	if c.Code != "" {
		card.Code = &c.Code
	}
	return card
}

func toClassWork(work *game.ClassWork) *ClassWork {
	if work == nil {
		return nil
	}
	return &ClassWork{
		LevelNumber:    work.LevelNumber,
		TitleBn:        work.TitleBn,
		TitleEn:        work.TitleEn,
		DueOn:          work.DueOn.Format(dayLayout),
		Rounds:         work.Rounds,
		RoundsPassed:   work.RoundsPassed,
		StudentsPassed: work.StudentsPassed,
	}
}

func toClassStudents(students []game.ClassStudent) []ClassStudent {
	out := make([]ClassStudent, 0, len(students))
	for _, st := range students {
		out = append(out, ClassStudent{
			Rank:         st.Rank,
			UserId:       st.UserID,
			DisplayName:  st.DisplayName,
			Avatar:       st.Avatar,
			WeekXp:       st.WeekXP,
			RoundsPassed: st.RoundsPassed,
		})
	}
	return out
}
