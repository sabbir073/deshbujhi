# দেশ বুঝি admin panel

The web panel the team uses to run the game: content, players, messages and settings.
It is a Next.js app that talks to the Go API under `/admin/v1` (see `api/admin.openapi.yaml`).

## Run it

1. Start the stack from the repository root (`docker compose ... up -d`), so the API listens on port 8080.
2. `pnpm install`
3. `pnpm dev`, then open http://localhost:3000

On a development machine the sign-in page offers a sign-in by e-mail. Use one of the
addresses of `infra/dev/seed_admin_team.sql`, such as `owner@deshbujhi.test`.
The first sign-in asks to set up two-step verification with an authenticator app.

## Commands

| Command          | What it does                                             |
| ---------------- | -------------------------------------------------------- |
| `pnpm dev`       | Runs the panel with live reload                          |
| `pnpm build`     | Builds the production bundle                             |
| `pnpm lint`      | Checks the code style                                    |
| `pnpm typecheck` | Checks the types                                         |
| `pnpm test`      | Runs the unit tests                                      |
| `pnpm api`       | Writes `src/lib/api/schema.d.ts` again from the API spec |

Run `pnpm api` after every change to `api/admin.openapi.yaml`.

## Layout

- `src/app` holds the pages. Everything behind the sign-in lives in `(panel)`.
- `src/components/ui` holds the building blocks (button, card, table, dialog).
- `src/components/shell` holds the side bar, the top bar and the page header.
- `src/lib/api` holds the typed API client and the data hooks.
- `public/icons` holds the icons, exported from the Figma file.

Colours, type and corners come from the Figma admin screens and are named in `src/app/globals.css`.
