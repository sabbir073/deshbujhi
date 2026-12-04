# Desh Bujhi engineering plan

*Version 2, 5 December 2026: API in Go, admin in Next.js, self-hosted crash reports, app ID `com.smartlab.deshbujhi`, Docker Desktop until the VPS is ready.*

*Version 1, 5 December 2026. Covers the Android app, the self-hosted backend, the admin web panel and the public website. iOS comes later and reuses the same backend.*

**Sources of truth, in order:** the product plan (`spec/Desh Bujhi final app plan.md`, "the product plan"), the Figma file [Desh Bujhi app design](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB) (~90 app screens, 23 admin screens, motion specs, art), then this document. When they disagree on *what* the product does, the product plan wins. This document decides *how* it is built.

**What changed from the product plan:** Supabase is dropped. Everything runs as Docker containers on one VPS with our own domain, developed first on Docker Desktop on the Smart_Lab PC. Section 8 of the product plan (the data model and server functions) is kept as the functional spec and re-implemented on plain PostgreSQL with our own API.

Decisions marked "decided" were confirmed by the product owner; everything else is decided here with the reason, and can be changed.

---

## 1. System overview

```
 Android app â”€â”€HTTPS/JSONâ”€â”€â”
 (Kotlin, Compose)         â”‚
                           â–¼
 Admin panel â”€â”€â”€â”€â”€â”€â”€â–º  Caddy (TLS, reverse proxy, static files, caching)
 (Next.js)                 â”œâ”€â”€â–º admin    Next.js server (admin UI)
 Public site â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¤
 (static HTML)             â”œâ”€â”€â–º api      Go REST API + background jobs (River)
                           â”‚       â”‚
                           â”‚       â”œâ”€â”€â–º postgres  PostgreSQL 18 (all data)
                           â”‚       â”œâ”€â”€â–º valkey    leaderboards, rate limits, caches, locks
                           â”‚       â””â”€â”€â–º /data/media (Docker volume, uploaded images)
                           â””â”€â”€â–º imgproxy  resizes and converts media on the fly (WebP/AVIF)

 Outside services (cannot be self-hosted): Firebase Cloud Messaging (push),
 Google Sign-In, Play Integrity API, an AI model API (question drafts), an SMTP relay (admin email).
```

One domain, four hostnames:

| Host | Serves |
|---|---|
| `deshbujhi.com` | Public website, privacy policy, terms, account deletion page, share and duel link landing pages, `/.well-known/assetlinks.json` for Android App Links |
| `api.deshbujhi.com` | Player API (`/v1/...`) and admin API (`/admin/v1/...`) |
| `admin.deshbujhi.com` | Admin panel (Next.js); its `/api` path is proxied to the admin API so the session cookie stays first-party |
| `media.deshbujhi.com` | Images through imgproxy, cached by Caddy |

Staging uses the same layout under `staging.` subdomains.

---

## 2. Stack decisions

### 2.1 Backend: Go (decided, 5 December 2026)

| Layer | Choice | Why |
|---|---|---|
| Language | Go 1.27 | Compiled, fast, low and steady memory use (tens of MB), simple concurrency; a single static binary in a ~20 MB container |
| HTTP | `net/http` with the chi router | Standard library speed, idiomatic middleware, no framework lock-in |
| API contract | OpenAPI 3.0 spec written first (`api/openapi.yaml`); server interfaces generated with oapi-codegen | One contract; the Next.js and Android clients are generated from the same file, so they can't drift from the server |
| Database access | pgx v5 + sqlc (SQL written by hand, Go code generated) | Fastest PostgreSQL driver for Go, type-safe queries, no ORM surprises |
| Migrations | goose, plain `.sql` files in Git, embedded in the binary | Reviewable, run on start-up |
| Background jobs | River (PostgreSQL-backed job queue) | Transactional, cluster-safe jobs without another service: auto-submit, reminders, leaderboards, leagues, stats, clean-up |
| Cache, rate limits, leaderboards | Valkey 8 through valkey-go | Sorted sets make live leaderboards cheap |
| Auth tokens | Our own JWT (EdDSA) + opaque rotating refresh tokens | No third-party auth server; see section 5 |
| Password hashing (admins) | Argon2id (`golang.org/x/crypto/argon2`) | Current best practice |
| Push | FCM HTTP v1 API with a service account | The only reliable push on Android |
| Logs | `log/slog` JSON to stdout | Standard library, structured |
| Metrics | Prometheus client | Request rates, latency, job health |

**Scale.** Each API container is stateless, so more containers (or a second VPS behind a load balancer) add capacity. PostgreSQL carries the durable work and Valkey absorbs the hot reads (leaderboards, config, home data). For a million registered players, the design choices in sections 4, 6.4 and 10 (server-side marking in one transaction, partitioned tables, cached boards, batched stats) matter more than the language; Go leaves the most headroom per server.

**Considered:** NestJS (Node.js) shares a language with Next.js but needs several times more CPU and memory per request. Kotlin/Ktor shares models with Android but uses ~250 MB of RAM per instance. The generated OpenAPI clients give us the main benefit of both.

### 2.2 Admin panel: Next.js (decided, 5 December 2026)

Next.js 16 (App Router) + React + TypeScript, TanStack Query and TanStack Table for the big lists, react-hook-form + zod for the editors, Tailwind CSS 4 + shadcn/ui themed to the Figma admin screens, Recharts for charts. Built as a `standalone` output and run as its own small container. The API client is generated from `api/openapi.yaml`. Route handlers proxy `/api/*` to the Go admin API so the admin session cookie stays first-party.

### 2.3 Public website (decided)

Plain static HTML and CSS (no framework) in Bangla and English: home, privacy, terms, disclaimer and sources, contact, account deletion, `/d/{code}` duel landing, `/u/{username}` share landing. The deletion page uses a small script that calls the API (sign in with Google, or a one-time code shown in the app). Served by Caddy.

### 2.4 Android (decided, details in section 7)

Application ID **`com.smartlab.deshbujhi`** (decided; permanent after the first Play upload). Kotlin 2.5, Jetpack Compose with Material 3 (themed from the Figma tokens), Navigation 3, Hilt, Retrofit 3 + OkHttp 5 + kotlinx.serialization (models generated from `api/openapi.yaml`), Room, DataStore, WorkManager, Coil 3, Credential Manager for Google sign-in, Firebase Messaging only, Play Integrity, Play In-App Review and In-App Updates. `minSdk 26` (Android 8.0, product plan E8), `compileSdk 37`, `targetSdk 37` (Play requires 36 or higher for new apps).

### 2.5 Crash reports and analytics: self-hosted (decided, 5 December 2026)

Crash and error reports from the app, API and admin panel go to a GlitchTip container (Sentry-compatible, far lighter than Sentry); the app uses the small Sentry Android core SDK pointed at it. Analytics events go to our own API and land in a PostgreSQL `analytics_events` table that the admin overview reads. All data stays on our server, the Data safety form stays simple, and the app carries no Firebase Analytics or Crashlytics. Push still uses Firebase Cloud Messaging, because Android has no reliable self-hosted alternative.

### 2.6 Versions

Every dependency is pinned in one place (`go.mod`, `android/gradle/libs.versions.toml`, `admin/package.json`, image tags in `compose.yaml`). All are the latest stable releases when added, checked against each project's release page. Renovate opens weekly update pull requests so they stay current. Current lines (December 2026): Go 1.27, pgx 5.13, chi 5.5, River 0.51, sqlc 1.31, Next.js 16.5, Kotlin 2.5, Android Gradle Plugin 9.5, Gradle 9.9, PostgreSQL 18, Valkey 8, Caddy 2.

---

## 3. Repository layout

One Git monorepo ([sabbir073/deshbujhi](https://github.com/sabbir073/deshbujhi)), so a change to the API contract, its server code, the app and the admin panel lands in one commit.

```
deshbujhi/
â”œâ”€â”€ docs/                    engineering plan, ADRs, runbooks, API notes
â”œâ”€â”€ api/openapi.yaml         the API contract (source of truth for server and clients)
â”œâ”€â”€ backend/                 Go API: cmd/, internal/, migrations/, queries/ (sqlc), tests
â”œâ”€â”€ admin/                   Next.js admin panel (pnpm), generated API client
â”œâ”€â”€ web/                     static public website
â”œâ”€â”€ android/                 Android Studio project (Gradle), multi-module
â”œâ”€â”€ infra/
â”‚   â”œâ”€â”€ compose.yaml         base services
â”‚   â”œâ”€â”€ compose.dev.yaml     local overrides (ports, Mailpit)
â”‚   â”œâ”€â”€ compose.prod.yaml    production overrides (limits, read-only, secrets)
â”‚   â”œâ”€â”€ caddy/Caddyfile
â”‚   â”œâ”€â”€ backup/              pgBackRest + restic config and scripts
â”‚   â””â”€â”€ scripts/             deploy, restore, rotate-secrets
â”œâ”€â”€ content/                 question import templates, style guide, seed CSVs
â”œâ”€â”€ design/                  assets exported from Figma (SVG sources, WebP), token export
â””â”€â”€ .github/workflows/       CI
```

---

## 4. Data model (PostgreSQL 18)

The tables of product plan section 8 are kept with the same names and fields. Changes for self-hosting:

- **IDs:** `uuid` primary keys generated with PostgreSQL 18's `uuidv7()` (time-ordered, index-friendly). Small lookup tables (districts, zones, levels) keep integer IDs.
- **Accounts replace Supabase Auth:**
  - `users` (id, created_at, status active/banned/deleted, is_guest, deleted_at)
  - `user_identities` (user_id, provider `google`, subject, email, linked_at); unique (provider, subject)
  - `refresh_tokens` (id, user_id, device_id, token_hash, family_id, expires_at, revoked_at, replaced_by)
  - `devices` (id, user_id, install_id, fcm_token, app_version, os_version, model, integrity_verdict, last_seen)
  - `profiles` stays as in the product plan, keyed by `users.id`.
- **Admins are separate from players:** `admin_users` (email, password_hash, totp_secret encrypted, role, status, last_login), `admin_sessions`, `admin_invites`. Roles: super_admin, editor, reviewer, analyst, support (product plan 6.10).
- **Media:** `media_files` (id, kind, path, mime, width, height, bytes, sha256, uploaded_by, created_at). Content tables store a media ID, never a raw URL, so storage can move without rewriting rows.
- **Analytics (option A):** `analytics_events` (id, user_id, device_id, name, props jsonb, app_version, occurred_at, received_at), partitioned by month, raw rows kept 13 months; daily roll-up tables feed the admin overview.
- **Notifications:** `notification_log` (user_id, type, sent_at, opened_at, campaign_id) enforces "at most two reminders a day" and gives open rates.
- **Content versioning:** `questions.version` increments on every published edit; `round_attempts` stores question ID and version, so an answer review always shows the text the player actually saw.
- **Partitioning:** `round_attempts` and `analytics_events` are range-partitioned by month from day one; at 10,000 daily players that is a few million rows a month.
- **Integrity in the database:** foreign keys everywhere, `CHECK` constraints for game rules (score 0 to 10, stars 0 to 3), unique constraints that make double submits impossible (one `submitted_at` per attempt), and a `coin_transactions` ledger from which `profiles.coins` is derived and checked nightly.

Players can never read answers: the API serves questions through a projection that leaves out `is_correct`, `correct_position` and `pair_key`, and the database role the API uses for player requests has no grant on raw answer columns in views used for player reads (defence in depth).

The full schema is written as goose migrations (`backend/migrations`) and documented with an ER diagram in `docs/data-model.md`.

---

## 5. Authentication and accounts

### 5.1 Guest first

1. First launch: the app creates a random `install_id` (UUID kept in DataStore; not an advertising or hardware ID).
2. `POST /v1/auth/guest` with the install ID and a Play Integrity token. The server checks the verdict, creates a `users` row with `is_guest = true`, a profile with a generated name (for example "à¦…à¦¤à¦¿à¦¥à¦¿ à§ªà§®à§¨à§§"), and returns an access token (JWT, 15 minutes) and a refresh token (opaque, 90 days, rotating).
3. The player can play Level 1 at once.

### 5.2 Google sign-in and linking

1. The app uses **Credential Manager** with the Google ID option (`GetGoogleIdOption`, server client ID, nonce from the server).
2. `POST /v1/auth/google` with the ID token while signed in as the guest. The server verifies the token's signature (Google's published keys, cached), audience, issuer, expiry and nonce.
3. If that Google account is new, it is **linked to the current guest user**: same user ID, so every round, XP and badge stays. `is_guest` becomes false.
4. If that Google account already has a Desh Bujhi user (for example a reinstall), the app shows a choice: "continue with your saved account" (the guest's data is discarded after confirmation) or cancel. Progress is never merged silently, because merging two progress trees creates leaderboard and duplicate-pass bugs.
5. Signing out of a Google account returns the app to a fresh guest.

Guest-only accounts with no activity for 180 days are deleted by a nightly job (disclosed in the privacy policy).

### 5.3 Tokens

- Access JWT signed with EdDSA (Ed25519), claims: `sub`, `sid`, `guest`, `exp`; keys rotate with a `kid`.
- Refresh tokens are stored hashed (SHA-256) with a family ID. Reusing an old refresh token revokes the whole family (theft detection).
- On the phone, tokens are encrypted with an AES-GCM key held in the Android Keystore and stored in DataStore. Backup is excluded for that file (`dataExtractionRules`).

### 5.4 Account deletion (Play policy)

- In app: Settings â†’ Delete account â†’ explanation â†’ confirm. `DELETE /v1/me` marks the account deleted, revokes tokens, removes the profile from leaderboards at once and erases personal data (name, username, avatar, identities, devices, FCM tokens, friends, class memberships) within 24 hours by a job. Anonymous aggregates (question accuracy counts) are kept because they cannot identify anyone.
- On the web: `deshbujhi.com/delete-account` lets a player sign in with Google, or enter a one-time code shown in the app, and request the same deletion. This URL goes in the Play Console.

### 5.5 Admin sign-in

Email and password (Argon2id) plus **mandatory TOTP** two-factor, invite-only. Session cookie: `HttpOnly`, `Secure`, `SameSite=Strict`, 12-hour idle timeout, bound to the admin host. Five failed attempts lock the account for 15 minutes. Every admin write goes to `audit_log` with before and after values.

---

## 6. API

### 6.1 Conventions

- REST over HTTPS, JSON, base path `/v1` for players and `/admin/v1` for the admin panel.
- Errors follow RFC 9457 `application/problem+json` with a stable `code` (for example `round_deadline_passed`) that the app maps to Bangla and English messages.
- Cursor pagination (`?cursor=&limit=`), `ETag` + `If-None-Match` on content that rarely changes (levels, banners, config).
- `Idempotency-Key` header on every write the app may retry (submit, report, purchase with coins).
- All times are UTC in ISO 8601; "day" logic (streaks, daily rule, weekly reset) uses `Asia/Dhaka`.
- Every response carries `X-Server-Time`, which the app uses to correct its clock for timers.
- `X-App-Version` on every request; below `min_version` the API answers `426` and the app shows the forced-update screen.

### 6.2 Player endpoints

| Area | Endpoints |
|---|---|
| Auth | `POST /auth/guest`, `POST /auth/google`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/nonce` |
| Me | `GET /me`, `PATCH /me` (name, username, district, area type, language), `PUT /me/avatar` (choose preset or upload), `DELETE /me`, `GET/PUT /me/settings`, `GET/PUT /me/notification-prefs` |
| Devices | `PUT /devices/current` (FCM token, versions) |
| Config | `GET /config` (min version, maintenance, feature switches, theme of the day) |
| Home | `GET /home` (one call: streak, today's goal, continue target, banners, daily challenge state, unread announcements, mascot state) |
| Levels | `GET /levels/current`, `GET /levels/{n}` (only passed or current levels), `POST /levels/{n}/reset` |
| Rounds | `POST /levels/{n}/rounds/{r}/attempts` (start or replay; returns questions without answers, `deadline_at`), `PUT /attempts/{id}/answers` (autosave, sequence-numbered), `POST /attempts/{id}/submit`, `GET /attempts/{id}/result`, `GET /attempts/{id}/review` |
| Practice | `POST /practice/mistakes` (untimed, no XP) and its submit |
| Daily challenge | `GET /daily`, `POST /daily/attempts`, `POST /daily/attempts/{id}/submit` |
| Rewards | `GET /me/badges`, `GET /me/office-cards`, `GET /offices?query=` (directory), `GET /offices/{id}`, `POST /shop/{item}` (streak shield, avatar frame; coins only) |
| Leaderboards | `GET /leaderboards/weekly`, `/alltime`, `/district`, `/friends`, `GET /leagues/current` |
| Social | `GET /users/{username}`, `GET/POST/DELETE /friends`, `POST /duels`, `GET /duels/{code}`, `POST /duels/{code}/attempts`, submit |
| Classroom | `POST /classes`, `POST /classes/join`, `GET /classes/{id}`, `POST /classes/{id}/assignments`, `GET /classes/{id}/progress` |
| Messages | `GET /announcements`, `POST /announcements/{id}/read`, `GET /events/active` |
| Reports | `POST /questions/{id}/reports` |
| Analytics | `POST /events` (batched, up to 50 per call) |

### 6.3 Admin endpoints

One resource group per admin screen in Figma page 14 (23 screens): auth (sign-in, TOTP set-up), overview metrics, users (search, detail, ban, adjust coins/XP, export), levels and comments, questions (CRUD for all five types, bulk import with row errors, export, duplicate finder, health), AI drafts, review queue, sources, laws, offices, reports, announcements, banners and events, daily challenge planner, push campaigns, leaderboards and flags, classrooms, team and invites, audit log, app settings, media upload. Permissions are checked per route against the admin role.

### 6.4 Game engine rules on the server

All rules from product plan section 2 are enforced only on the server:

- **Level set:** the first time a player opens a level (or resets it) the server draws 50 published questions from that level's bank, unseen first, then those answered wrong or seen longest ago, then random; stored in `user_level_sets`. Rounds 1 to 5 use slices of 10.
- **Replay:** a replay draws 10 fresh questions from the 200 with the same priority, never the same 10 as the previous attempt.
- **Start:** `start_round` checks the round is open for this player, creates `round_attempts` with `deadline_at = now + level.time_limit_seconds`, shuffles option order per attempt, and returns questions with per-attempt option IDs (so an option ID seen in one attempt says nothing about another).
- **Autosave:** answers are saved as the player taps (debounced on the phone). Last write wins by sequence number. Writes after `deadline_at + 15 s` are rejected.
- **Submit:** marks answers, records score, stars (9 = 1 star, 10 = 2 stars, 10 in under 5 minutes = 3 stars), awards XP only for a first pass or a new personal best, coins through the ledger, badges, office cards, unlocks the next round or level, picks the level comment on a level pass, updates streak and daily activity, updates Valkey leaderboards. All in one database transaction.
- **Auto-submit:** a job every 30 seconds submits attempts whose deadline plus grace has passed, using the saved answers. If the app comes back later it simply shows that result.
- **Time is the server's:** the phone shows a countdown from `deadline_at` corrected by `X-Server-Time`, so changing the phone's clock or leaving the app does nothing.

---

## 7. Android app

### 7.1 Architecture

Recommended app architecture (UI â†’ ViewModel â†’ repository â†’ data sources), unidirectional data flow, `StateFlow` UI state, one-off effects as events, Kotlin coroutines and Flow throughout.

Modules (a lean version of Google's Now in Android layout; each module has one job, builds in parallel, and keeps feature code apart):

```
:app                       Application, MainActivity, navigation graph, DI wiring
:core:model                domain models (pure Kotlin)
:core:common               dispatchers, result types, time source, Bangla number formatting
:core:network              Retrofit services, auth interceptor and authenticator, shared DTOs
:core:database             Room: cached content, pending answers, outbox for events
:core:datastore            DataStore: tokens (Keystore-encrypted), settings
:core:data                 repositories, sync, offline queue
:core:designsystem         theme (colours, type, shapes from Figma), components, icons, motion
:core:ui                   shared screen pieces (mascot, timer ring, answer tile, share card)
:core:notifications        channels, FCM service, notification builders
:feature:onboarding  :feature:auth  :feature:home  :feature:level  :feature:round
:feature:review  :feature:rewards  :feature:daily  :feature:leaderboard  :feature:social
:feature:classroom  :feature:messages  :feature:profile  :feature:settings
build-logic/               Gradle convention plugins (one place for SDK levels, Compose, lint, R8)
```

### 7.2 Libraries (all latest stable, nothing extra)

Compose BOM + Material 3, Navigation 3, Lifecycle ViewModel Compose, Hilt + KSP, Retrofit 3, OkHttp 5, kotlinx.serialization, kotlinx-datetime, Room, DataStore, WorkManager, Coil 3, Credential Manager + Google ID, Firebase Messaging (BOM), Play Integrity, Play Review, Play App Update, Core SplashScreen, Profile Installer (baseline profiles). Crash reporting per section 2.5. No Lottie, no Gson, no RxJava, no Accompanist.

### 7.3 Design system from Figma

- **Colours:** the Figma "Color" variable collection (bg, accent, text, border, mascot and flag groups, light and dark modes) becomes `DeshColors` in `:core:designsystem`, mapped onto a Material 3 `ColorScheme` plus extra game colours. Special-day themes (21 Feb, 26 Mar, 14 Apr, 16 Dec) are colour overrides delivered by `/config`.
- **Type:** Baloo Da 2 (display, labels, numbers), Hind Siliguri (body), Nunito (Latin labels), at the exact sizes in the Figma type scale. Fonts are bundled but subset to Bengali, Latin and digits and limited to the weights used, which saves about 70% of font size.
- **Numbers:** Bangla digits everywhere in Bangla mode through one formatter.
- **Shapes and spacing:** radius 8/12/16/24/full and spacing 4 to 32 from Figma tokens.
- **Game buttons:** the 4 px "press" edge from the Figma effects, built once as `PressableButton` with haptics.
- **Motion:** Figma page 15 specs implemented with Compose animation APIs (spring and tween values copied from the spec); confetti and the timer ring drawn with `Canvas`. No animation library.
- **Art:** mascot poses, badges, level illustrations, avatars and icons are exported from Figma as SVG and converted to Android vector drawables where they stay simple; complex illustrations become WebP at the needed densities. Nothing is downloaded at first launch except level art for levels beyond what is bundled, which comes through imgproxy and Coil's disk cache.
- **Dark mode and English:** both are in Figma (pages 12 and 13) and both ship. Language switching uses per-app language preferences (`AppCompatDelegate.setApplicationLocales` / `LocaleManager`), with `locales_config.xml`.

### 7.4 Round screen (the core)

- Questions and options arrive in one `start` call and are cached in Room, so a network drop mid-round loses nothing.
- Every answer change is written to Room first, then pushed to `PUT /answers` by a debounced sync; if offline, WorkManager retries.
- The countdown is computed from `deadline_at` and the server clock offset, never from a local timer that could pause.
- Submitting while offline queues the submit; the server auto-submits at the deadline anyway, so the result is the same either way.
- Five question types as five composables sharing one answer-state model: MCQ, true/false, scenario with picture, order (drag to reorder, with up/down buttons for accessibility) and match pairs (tap-to-pair, also screen-reader friendly).
- `FLAG_SECURE` is **not** used (players should be able to screenshot results); copying question text is disabled.

### 7.5 App size target: under 10 MB download

- R8 full mode with resource shrinking, `isMinifyEnabled` and `isShrinkResources` on release.
- Android App Bundle so Play serves only the needed density and language splits; no native libraries at all, so no ABI splits and automatic 16 KB page-size compliance.
- Vector drawables and WebP only; subset fonts; no unused Material icon artifacts (icons copied as vectors).
- Size budget checked in CI with a script that fails the build if the universal APK grows past the budget.
- Baseline profile and startup profile generated by a Macrobenchmark module for fast cold start on 2 to 3 GB phones.

### 7.6 Google Play policy checklist built into the code

| Policy area | How the app meets it |
|---|---|
| Target API | `targetSdk 37` (requirement is 36+) |
| Account deletion | In-app and web flows (section 5.4) |
| Permissions | Only `INTERNET`, `POST_NOTIFICATIONS` (asked in context with an explainer screen, after the first round), `ACCESS_NETWORK_STATE`. No storage, location, contacts or phone permissions |
| Photos | Avatar upload uses the Android Photo Picker, which needs no permission |
| Data safety | Matches what is actually sent; documented in `docs/data-safety.md` and kept in sync with code review |
| Government information | Independence disclaimer on the sources screen, onboarding and store listing; every question shows its official source link |
| User-generated content | Usernames and class names filtered against a Bangla and English block list; report and block for profiles; admins can rename or ban |
| Edge-to-edge and predictive back | Enabled and tested (required behaviour on Android 15 and later) |
| Large screens | No orientation or resize locks (Android 16 ignores them on large screens); layouts adapt with window size classes |
| Families | Rated 13+, not in the Families programme, no ads |
| Notifications | Separate channels per type, user controls each, at most two reminders a day |
| Backup | `dataExtractionRules` excludes tokens |
| Network | HTTPS only; cleartext allowed solely in debug builds for local testing |

### 7.7 Build types and flavours

- `debug` (talks to the local Docker backend), `staging`, `release` (production). Base URL, Google client ID and Firebase config differ per variant.
- Release signing: Play App Signing; the upload key lives outside the repo, referenced through `keystore.properties` that is git-ignored.

### 7.8 Testing on your phone over wireless debugging

1. Phone and PC on the same Wi-Fi. Developer options â†’ Wireless debugging â†’ Pair with code; `adb pair <ip:port>` then `adb connect <ip:port>`, or pair from Android Studio's device manager.
2. `adb reverse tcp:8080 tcp:8080` so the phone's `localhost:8080` reaches the API in Docker on the PC. This also works over wireless debugging and avoids opening Windows firewall ports.
3. Run the `debug` variant from Android Studio.

A helper script `scripts/phone.ps1` will do steps 1 and 2.

---

## 8. Notifications

- **Transport:** Firebase Cloud Messaging HTTP v1 from the API, using a service account key kept as a Docker secret.
- **Channels:** reminders, game updates (new levels, report fixed), announcements, social (duels, friends, league result). The player can turn each off in the app or in system settings.
- **Daily reminder job** (every 5 minutes): players whose reminder time (default 8 PM Asia/Dhaka) has passed today, who have not finished a round today, have reminders on, and have fewer than two reminders today. The 10 PM streak warning goes only to players with a streak of 2 or more. Messages use the mascot's voice in the player's language, from templates the admin can edit.
- **Campaigns:** the admin push composer targets all players, a level range, a district or a class, now or scheduled; sending is batched (500 tokens per request), and dead tokens are removed.
- **Deep links:** every notification opens the exact screen (next round, duel, announcement) through Navigation 3 routes.
- **Delivery and opens:** logged in `notification_log`; the app reports opens.

---

## 9. Storage and media

- Uploaded files are stored on a Docker volume (`/data/media`) under content-addressed paths (`ab/cd/<sha256>.<ext>`), backed up off-site (section 11.4). This keeps the stack small; the storage code sits behind one interface, so moving to S3-compatible object storage later is a configuration change.
- **Upload rules:** avatars up to 5 MB, admin images up to 10 MB; the type is checked from file bytes, not the name; images are re-encoded on upload, which also strips EXIF location data.
- **Serving:** imgproxy produces the size and format each screen needs (WebP or AVIF) from signed URLs, so nobody can use it as an open image resizer. Caddy caches results with long cache headers.
- **App bundle vs network:** onboarding, mascot, badges and the first levels' art ship in the app; later level art and banners come from the network.

---

## 10. Security and anti-cheat

### 10.1 Server and API

- TLS everywhere with automatic certificates (Caddy), HSTS, modern ciphers only.
- Only ports 22, 80 and 443 open on the VPS (ufw); SSH keys only, no root login, fail2ban; automatic security updates.
- Containers run as non-root with read-only root file systems where possible, no Docker socket mounted, resource limits set. PostgreSQL and Valkey are not reachable from outside the Docker network.
- The API connects with a least-privilege database role (no DDL, no superuser); migrations run with a separate role.
- Secrets (database passwords, JWT keys, FCM service account, AI key, SMTP) as Docker secrets or a root-only `.env`, never in Git; a `secrets.example` lists them.
- Input validation on every request (size limits, enums, lengths); parameterised SQL only; JSON body size limit.
- Rate limits in Valkey per user, per device and per IP (for example 30 answer saves a minute, 10 starts a minute, 5 sign-ins a minute).
- Admin panel: CSP, `X-Frame-Options: DENY`, CSRF protection (SameSite=Strict cookie plus a header token), 2FA, audit log, role checks per route.
- Dependency and image scanning in CI (OWASP dependency-check / `pnpm audit`, Trivy for images).
- A security review against the OWASP API Top 10 and MASVS before launch (product plan Phase 3).

### 10.2 Fair play

- Answers are marked only on the server; correct answers never reach the phone before submit.
- Per-attempt option IDs and option shuffling make answer sharing between players useless.
- Server-owned deadlines; late writes rejected.
- XP only for first passes and personal bests, so replays cannot be farmed.
- **Play Integrity** at guest sign-up and on round start (cached per device for a few hours to stay within quota); failed verdicts can still play but are hidden from leaderboards.
- Automatic flags: average under 3 seconds a question, many perfect rounds in a short time, many accounts on one install ID, impossible XP jumps. Flagged accounts are hidden from boards until an admin reviews them (product plan 6.8).

---

## 11. Infrastructure and deployment

### 11.1 Containers

| Service | Image | Notes |
|---|---|---|
| caddy | `caddy:2` | TLS, reverse proxy, serves admin SPA and website, caches media |
| api | our image, built by CI (static Go binary on distroless) | Runs migrations at start; health endpoint `/health` |
| postgres | `postgres:18` | Tuned for the VPS size; WAL archiving to off-site storage |
| valkey | `valkey/valkey:8` | Persistence on (AOF) for leaderboards; rebuilt from PostgreSQL if lost |
| imgproxy | `ghcr.io/imgproxy/imgproxy` | Signed URLs only |
| glitchtip (+ worker) | `glitchtip/glitchtip` | Self-hosted crash and error reports (section 2.5) |
| backup | our small image with pgBackRest and restic | Nightly full and continuous WAL; media snapshot |
| mailpit | `axllent/mailpit` | Local development only: catches admin emails |

Local development: `docker compose -f infra/compose.yaml -f infra/compose.dev.yaml up -d` on Docker Desktop. The API can also run from IntelliJ or Gradle against the Dockerised database for fast reloads.

### 11.2 VPS **[ASK: provider and domain]**

Start with one VPS: 4 vCPU, 8 GB RAM, 160 GB NVMe, Ubuntu 26.04 LTS, in a region close to Bangladesh (Singapore or Mumbai) for low latency. That comfortably handles tens of thousands of daily players for this workload; the database is small (questions are text). Staging runs on the same VPS as a separate Compose project with its own database and subdomains until traffic justifies a second machine.

### 11.3 Deploying

1. CI builds and tests on every push; on a tag it builds the API image and admin and website bundles and pushes them to GitHub Container Registry.
2. A deploy script over SSH: take a database snapshot, `docker compose pull`, `docker compose up -d`; the API applies migrations at start. Migrations are written backward-compatible (expand, then contract) so a rollback to the previous image works.
3. Health checks and a smoke test after deploy; automatic rollback to the previous tag if the API health check fails.

### 11.4 Backups and recovery

- PostgreSQL: pgBackRest full backup nightly plus continuous WAL archiving to off-site S3-compatible storage, kept 30 days (point-in-time recovery).
- Media volume: restic snapshot nightly to the same off-site storage.
- A restore to a scratch container is tested before launch and every quarter (product plan Phase 10), with a runbook in `docs/runbooks/restore.md`.

### 11.5 Monitoring

- Uptime checks on `/health` for API, admin and website from an outside service, alerting by email or Telegram.
- Errors: GlitchTip (section 2.5) for app, API and admin panel.
- Metrics: the API exposes Prometheus metrics; a small Prometheus + Grafana pair runs on the VPS behind the admin auth for request rates, latency, database load, job runs and disk space, with alerts on disk over 80%, error rate spikes and failed backups.

---

## 12. Admin panel details

- Built screen by screen from Figma page 14 (23 screens), all wired to real endpoints.
- **Question editor:** one form with a type switch (MCQ, true/false, scenario, order, match), live phone preview using the same layout as the app, required source and quote, difficulty, topic, office, law, location note, action card.
- **Bulk import:** download the Excel/CSV template, upload, see a row-by-row error report, then commit the valid rows as drafts. Parsing happens on the server.
- **AI draft tool:** pick a source passage; the API calls the AI model with a fixed prompt per question type and stores results in `ai_drafts`, then into the review queue as drafts. The API key stays on the server. Drafts can never be published without a human reviewer, and writers cannot publish their own questions.
- **Review workflow:** Draft â†’ In review â†’ Published â†’ Retired, second review required for law levels (13 to 18), enforced by the API.
- **Coverage meter:** a level cannot be published under its minimum published question count.
- **Everything editable without an app release:** level rules, XP and coin values, reminder copy and time, feature switches, minimum app version, maintenance message.

---

## 13. Testing

| Layer | What and how |
|---|---|
| Backend unit | Game rules (scoring, stars, XP, streak, unseen-first picking, unlocks) as pure functions with exhaustive tests |
| Backend integration | Go `httptest` against a real PostgreSQL started by testcontainers-go; every endpoint, every permission, "a player can never see answers", deadlines, idempotency, double-submit |
| Load | k6 script: 10,000 players starting rounds within 10 minutes; target p95 round start under 1 second (product plan Phase 3) |
| Android unit | ViewModels and repositories with fakes, coroutine test dispatchers and Turbine |
| Android UI | Compose UI tests for the round flow, review, level screen; Roborazzi screenshot tests for key screens in Bangla, English, light and dark |
| Android device | The timer edge cases from product plan Phase 7 (background, lock, kill, clock change, offline, submit at 0:00) on your phone and low-cost test phones |
| Admin | Vitest for forms and logic, Playwright for sign-in, question create-review-publish, bulk import |
| Accessibility | Compose accessibility checks in tests, TalkBack pass, 200% font scale pass |
| Static checks | Go: `go vet`, staticcheck, golangci-lint; Kotlin: ktlint, detekt, Android Lint (warnings as errors on release); TypeScript: ESLint and `tsc --noEmit` |

Every bug found gets a test that reproduces it before it is fixed.

---

## 14. CI (GitHub Actions)

- On pull request: backend build, tests (testcontainers-go), golangci-lint, govulncheck, OpenAPI spec lint; Android build, unit tests, lint, screenshot tests, APK size check; admin type check, lint, tests, build; Trivy image scan.
- On main: the above plus a staging deploy.
- On tag `vX.Y.Z`: production images, a signed release AAB uploaded to the Play internal testing track with the Gradle Play Publisher plugin (the service account key is a CI secret).
- Renovate for dependency updates.

---

## 15. Play release

1. Internal testing track from the first working build, for you and the team.
2. Closed testing with at least 12 testers for 14 days in a row (needed for personal developer accounts created after November 2023), as in product plan Phase 7.
3. Store listing, Data safety, content rating (13+), government information declaration, account deletion URL, privacy policy URL, reviewer notes explaining guest play.
4. Production with staged rollout 10% â†’ 50% â†’ 100%, watching crash-free rate and API errors.
5. Versioning: `versionName` follows semantic versioning; `versionCode` derived from it in Gradle.

---

## 16. Build order

Each milestone ends with something runnable and tested.

| # | Milestone | Done when |
|---|---|---|
| M0 | Repo, OpenAPI contract skeleton, Docker stack (Caddy, PostgreSQL, Valkey, imgproxy, GlitchTip, Mailpit), Go API skeleton with health, migrations, CI skeleton | `docker compose up` gives a healthy API on Docker Desktop |
| M1 | Schema for content and players, seed (64 districts, 20 levels, sample questions marked as test), guest and Google auth, admin auth with 2FA | Tokens issued and refreshed; admin can sign in |
| M2 | Game engine: level sets, start, autosave, submit, auto-submit, replay, reset, review, XP, stars, coins, streak | Integration tests cover every rule in product plan section 2 |
| M3 | Android foundation: modules, design system from Figma, fonts, navigation, splash, onboarding, guest and Google sign-in, home, level, round (all 5 types), result, review | A full round played on your phone against the local backend |
| M4 | Admin panel core: levels, comments, questions (all types), import, review workflow, sources, laws, offices, media upload | Content can be created and published without touching the database |
| M5 | Rewards and social: badges, office cards and directory, shop, mistakes practice, daily challenge, leaderboards and leagues, friends, duels and links, classroom, share cards | Each flow in product plan section 7 works end to end |
| M6 | Messages and engagement: announcements, banners, special-day themes and events, notifications and reminders, push composer, settings, help, sources screen, in-app review and update, forced update, maintenance | Every notification type received and opened on your phone |
| M7 | Admin remaining screens: overview analytics, users, reports queue, leaderboards and flags, classrooms, team, audit, app settings, AI draft tool | All 23 admin screens match Figma and work |
| M8 | Hardening: Play Integrity, rate limits, flags, accessibility, English, dark mode, offline, size and startup work, security review, load test | Exit criteria of product plan Phases 3, 5 and 7 met |
| M9 | VPS set-up, staging and production deploy, backups with a restore test, monitoring, public website | Production stack live on the domain |
| M10 | Play internal and closed testing, store listing, production rollout | App live on Google Play |

Content work (4,000 questions, comments, office cards, daily challenges) runs in parallel by the content team through the admin panel once M4 is done; it is not engineering work and is not counted here.

---

## 17. What I need from you

**Decisions:**
Answered on 5 December 2026: API in Go, admin in Next.js, self-hosted crash reports, app ID `com.smartlab.deshbujhi`, deploy on Docker Desktop until you provide the VPS (provider and domain still to come, needed at M9).

**Accounts you will need to create (I will give exact steps when we reach them):**
- Firebase project (for push) and its `google-services.json`. Needed at M6.
- Google Cloud OAuth client IDs (Android and Web) for Google sign-in, and Play Integrity enabled on the same Cloud project. Needed at M1 to test sign-in on your phone.
- Google Play developer account, which needs identity verification. Needed at M10, but verification can take days, so start early.
- An AI model API key for the draft tool (M7), an SMTP relay for admin emails (M9), off-site backup storage (M9).
- GitHub repository: done, [sabbir073/deshbujhi](https://github.com/sabbir073/deshbujhi). CI runs there.
