# Backend (Go API)

Go is not needed on the host; every command below runs in Docker from the repository root.

```sh
# Start or rebuild the local stack (API on http://127.0.0.1:8080)
docker compose -f infra/compose.yaml -f infra/compose.dev.yaml --env-file infra/.env up -d --build

# Regenerate code after editing api/openapi.yaml or backend/queries/*.sql
docker run --rm -v "$PWD:/repo" -w /repo/backend golang:1.27-alpine sh -c \
  "go tool oapi-codegen -config oapi-codegen.yaml ../api/openapi.yaml && CGO_ENABLED=0 go tool sqlc generate"

# Run the tests (they start their own PostgreSQL through the Docker socket)
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -e TESTCONTAINERS_RYUK_DISABLED=true \
  -v "$PWD:/repo" -w /repo/backend golang:1.27-alpine go test ./...
```

Layout: `cmd/api` (entry point), `internal/httpapi` (router, handlers, generated API types),
`internal/auth` (tokens and sign-in), `internal/store` (generated queries), `migrations` (goose SQL),
`queries` (sqlc input). Generated files end in `.gen.go` or carry a "Code generated" header; do not edit them.

## Demo level for local play

The database starts without content. To try the game before real questions exist,
load one demo level with 60 placeholder questions (local development only):

```sh
docker compose -f infra/compose.yaml -f infra/compose.dev.yaml --env-file infra/.env \
  exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < infra/dev/seed_demo_level.sql
```

The office cards and the office directory need offices. A first draft of twelve is in
`infra/dev/seed_offices.sql`; load it the same way. Its facts still need a check against
each office's own website before they reach players.

## How a round works

1. `GET /v1/levels/{number}` shows the level and the player's rounds. The player's
   question set is drawn the first time they open the level.
2. `POST /v1/levels/{number}/rounds/{round}/attempts` starts the timer on the server
   and returns ten questions without the answer key. Calling it again resumes the round.
3. `PUT /v1/attempts/{id}/answers` saves the whole answer sheet. Answers can change until submit.
4. `POST /v1/attempts/{id}/submit` marks the round. The server also submits a round by
   itself when its time runs out.
5. `GET /v1/attempts/{id}/review` shows every question with the right answer, wrong ones first.

All rules (pass mark, stars, XP, coins, streak) live in `internal/game/rules.go`.
