package adminapi

import (
	"context"
	"encoding/csv"
	"net/http"
	"time"

	"github.com/sabbir073/deshbujhi/backend/internal/httpx"
	"github.com/sabbir073/deshbujhi/backend/internal/store"
)

const (
	auditPageDefault = 50
	auditPageMax     = 200
	// The export reads the log in pages of this size.
	auditExportPage = 1000
)

// change describes one change for the audit log.
type change struct {
	// action is a stable key such as "level.publish".
	action string
	// summary says what was done, such as "Published level 20".
	summary string
	reason  string
	// targetType and targetID name what was changed, such as "user" and the player's id.
	targetType string
	targetID   string
}

// record writes a change to the audit log. It runs on the queries of the change itself,
// so a change and its record are saved together or not at all.
func (s *Server) record(ctx context.Context, q *store.Queries, by store.AdminMember, c change) error {
	return q.InsertAudit(ctx, store.InsertAuditParams{
		MemberID:   &by.ID,
		MemberName: by.Name,
		MemberRole: by.Role,
		Action:     c.action,
		Summary:    c.summary,
		Reason:     c.reason,
		TargetType: c.targetType,
		TargetID:   c.targetID,
		CreatedAt:  s.now(),
	})
}

func toAuditEntry(row store.ListAuditRow) AuditEntry {
	return AuditEntry{
		Id:         row.ID,
		At:         row.CreatedAt,
		MemberName: row.MemberName,
		Role:       Role(row.MemberRole),
		Summary:    row.Summary,
		Reason:     row.Reason,
	}
}

func (s *Server) AdminListAudit(w http.ResponseWriter, r *http.Request, params AdminListAuditParams) {
	limit := auditPageDefault
	if params.Limit != nil {
		limit = min(max(*params.Limit, 1), auditPageMax)
	}
	// One row more than asked for tells whether another page follows.
	rows, err := store.New(s.db).ListAudit(r.Context(), store.ListAuditParams{Before: params.Before, RowLimit: int32(limit + 1)})
	if err != nil {
		s.internalError(w, r, "list audit", err)
		return
	}
	page := AuditPage{Items: make([]AuditEntry, 0, min(len(rows), limit))}
	for i, row := range rows {
		if i == limit {
			last := rows[limit-1].ID
			page.NextBefore = &last
			break
		}
		page.Items = append(page.Items, toAuditEntry(row))
	}
	httpx.WriteJSON(w, http.StatusOK, page)
}

func (s *Server) AdminExportAudit(w http.ResponseWriter, r *http.Request) {
	if _, ok := allow(w, r, TeamSettings); !ok {
		return
	}
	w.Header().Set("Content-Type", "text/csv; charset=utf-8")
	w.Header().Set("Content-Disposition", `attachment; filename="deshbujhi-audit-log.csv"`)
	// The byte order mark makes spreadsheet programs read the Bangla text as UTF-8.
	_, _ = w.Write([]byte{0xEF, 0xBB, 0xBF})
	out := csv.NewWriter(w)
	_ = out.Write([]string{"when", "who", "role", "action", "reason"})

	q := store.New(s.db)
	params := store.ListAuditParams{RowLimit: auditExportPage}
	for {
		rows, err := q.ListAudit(r.Context(), params)
		if err != nil {
			// The header is already sent, so the file just ends early.
			s.logger.Error("export audit", "err", err)
			break
		}
		for _, row := range rows {
			_ = out.Write([]string{row.CreatedAt.UTC().Format(time.RFC3339), row.MemberName, string(row.MemberRole), row.Summary, row.Reason})
		}
		if len(rows) < auditExportPage {
			break
		}
		last := rows[len(rows)-1].ID
		params.Before = &last
	}
	out.Flush()
}
