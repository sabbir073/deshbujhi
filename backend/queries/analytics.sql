-- name: InsertAnalyticsEvents :exec
-- One row for each place of the three lists, which are equally long.
INSERT INTO analytics_events (user_id, app_version, name, props, occurred_at)
SELECT
    sqlc.arg(user_id)::uuid,
    sqlc.arg(app_version)::integer,
    unnest(sqlc.arg(names)::text[]),
    unnest(sqlc.arg(props)::jsonb[]),
    unnest(sqlc.arg(occurred_at)::timestamptz[]);
