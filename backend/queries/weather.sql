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

-- name: GetWeatherArea :one
SELECT hours, fetched_at, last_asked_at
FROM weather_areas
WHERE lat_half = $1
  AND lon_half = $2;

-- name: AddWeatherArea :exec
-- A new area waits for the updater. Nothing is added once there are max_areas.
INSERT INTO weather_areas (lat_half, lon_half, next_fetch_at, last_asked_at)
SELECT sqlc.arg(lat_half)::smallint, sqlc.arg(lon_half)::smallint, sqlc.arg(now)::timestamptz, sqlc.arg(now)::timestamptz
WHERE (SELECT count(*) FROM weather_areas) < sqlc.arg(max_areas)::int
ON CONFLICT (lat_half, lon_half) DO NOTHING;

-- name: TouchWeatherArea :exec
-- Many players may ask at once: only the first of them writes.
UPDATE weather_areas
SET last_asked_at = sqlc.arg(now)::timestamptz
WHERE lat_half = sqlc.arg(lat_half)
  AND lon_half = sqlc.arg(lon_half)
  AND last_asked_at <= sqlc.arg(asked_before)::timestamptz;

-- name: NextWeatherArea :one
-- Areas without a forecast come first, because a player is waiting; then the one due the longest.
SELECT lat_half, lon_half, last_modified
FROM weather_areas
WHERE next_fetch_at <= sqlc.arg(now)::timestamptz
  AND last_asked_at > sqlc.arg(asked_after)::timestamptz
ORDER BY fetched_at IS NOT NULL, next_fetch_at
LIMIT 1;

-- name: SaveWeatherArea :exec
UPDATE weather_areas
SET hours         = $3,
    last_modified = $4,
    fetched_at    = $5,
    next_fetch_at = $6
WHERE lat_half = $1
  AND lon_half = $2;

-- name: KeepWeatherArea :exec
UPDATE weather_areas
SET fetched_at    = $3,
    next_fetch_at = $4
WHERE lat_half = $1
  AND lon_half = $2;

-- name: PostponeWeatherArea :exec
UPDATE weather_areas
SET next_fetch_at = $3
WHERE lat_half = $1
  AND lon_half = $2;

-- name: DeleteForgottenWeatherAreas :exec
DELETE
FROM weather_areas
WHERE last_asked_at < sqlc.arg(asked_before)::timestamptz;
