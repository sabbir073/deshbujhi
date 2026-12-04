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
