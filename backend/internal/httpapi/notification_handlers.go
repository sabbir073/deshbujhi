package httpapi

import (
	"net/http"
)

func (s *Server) ListNotifications(w http.ResponseWriter, r *http.Request) {
	list, err := s.game.Notifications(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "list notifications", err)
		return
	}
	out := NotificationList{Items: make([]Notification, 0, len(list.Items)), Unread: list.Unread}
	for _, n := range list.Items {
		item := Notification{
			Id: n.ID, Kind: n.Kind, TitleBn: n.TitleBn, TitleEn: n.TitleEn, BodyBn: n.BodyBn, BodyEn: n.BodyEn,
			Ref: n.Ref, Actionable: n.Actionable, CreatedAt: n.CreatedAt.UTC(), Read: n.Read,
		}
		if n.Actor != nil {
			item.Actor = &NotificationActor{
				UserId: n.Actor.UserID, DisplayName: n.Actor.DisplayName, Avatar: n.Actor.Avatar, Frame: n.Actor.Frame,
			}
		}
		out.Items = append(out.Items, item)
	}
	writeJSON(w, http.StatusOK, out)
}

func (s *Server) ReadNotifications(w http.ResponseWriter, r *http.Request) {
	if err := s.game.ReadNotifications(r.Context(), identityFrom(r.Context()).UserID); err != nil {
		s.playError(w, r, "read notifications", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
