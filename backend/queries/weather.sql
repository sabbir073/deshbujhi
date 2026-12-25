-- name: NextWeatherDistrict :one
-- The district whose forecast has been due the longest.
SELECT d.id, d.latitude::float8 AS latitude, d.longitude::float8 AS longitude, COALESCE(w.last_modified, '')::text AS last_modified
FROM districts d
         LEFT JOIN district_weather w ON w.district_id = d.id
WHERE w.next_fetch_at IS NULL
   OR w.next_fetch_at <= sqlc.arg(now)::timestamptz
ORDER BY w.next_fetch_at NULLS FIRST, d.id
LIMIT 1;

-- name: SaveWeather :exec
INSERT INTO district_weather (district_id, hours, last_modified, fetched_at, next_fetch_at)
VALUES ($1, $2, $3, $4, $5)
ON CONFLICT (district_id) DO UPDATE SET hours         = excluded.hours,
                                        last_modified = excluded.last_modified,
                                        fetched_at    = excluded.fetched_at,
                                        next_fetch_at = excluded.next_fetch_at;

-- name: KeepWeather :exec
-- The service has nothing newer.
UPDATE district_weather
SET fetched_at    = $2,
    next_fetch_at = $3
WHERE district_id = $1;

-- name: PostponeWeather :exec
INSERT INTO district_weather (district_id, next_fetch_at)
VALUES ($1, $2)
ON CONFLICT (district_id) DO UPDATE SET next_fetch_at = excluded.next_fetch_at;

-- name: GetDistrictWeather :one
SELECT COALESCE(w.hours, '[]')::jsonb AS hours, w.fetched_at
FROM districts d
         LEFT JOIN district_weather w ON w.district_id = d.id
WHERE d.id = $1;
