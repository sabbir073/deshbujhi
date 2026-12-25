# Putting Desh Bujhi online

How to bring the server up on a VPS and how to send the app to Google Play.
Everything runs in Docker; the server needs nothing else installed.

## 1. What you need first

| What | Why |
|---|---|
| A VPS with Ubuntu, 4 vCPU and 8 GB RAM, with Docker installed | Runs every container |
| The domains `deshbujhi.com` and `deshbujhi.app` | The website and API, and the short links players share |
| A Google Cloud project with an OAuth "Web application" client | Google sign-in in the app, the admin panel and the delete-account page |
| A Firebase project with the Android app `com.smartlab.deshbujhi` | Push notifications |
| A Google Play developer account | Publishing the app |
| An SMTP relay (any provider) | E-mails from the error tracker |

## 2. DNS

Point these names at the server's IP address with `A` records (and `AAAA` if it has IPv6):

```
deshbujhi.com          www.deshbujhi.com       deshbujhi.app
api.deshbujhi.com      admin.deshbujhi.com     media.deshbujhi.com     errors.deshbujhi.com
```

Caddy gets the HTTPS certificates by itself once the names resolve. Ports 80 and 443 must be open.

## 3. Settings

Clone the repository on the server and make the settings file:

```sh
git clone https://github.com/sabbir073/deshbujhi.git && cd deshbujhi
cp infra/.env.example infra/.env
```

Fill in `infra/.env`. Each line is explained in the file. The secrets are made with
`openssl rand -hex 32` (and `openssl rand -base64 32` for `JWT_SIGNING_KEY`).
Set `ENVIRONMENT=production`, and leave `ADMIN_DEV_LOGIN` and `ADMIN_INSECURE_COOKIE` unset:
they exist only in the development file.

`infra/.env` and `infra/secrets/` never go into Git.

## 4. Start

```sh
docker compose -f infra/compose.yaml -f infra/compose.prod.yaml --env-file infra/.env up -d --build
```

The API applies the database changes by itself when it starts. Check:

- `https://api.deshbujhi.com/health` answers.
- `https://deshbujhi.com` shows the website, and `https://deshbujhi.app/.well-known/assetlinks.json` shows JSON.
- `https://admin.deshbujhi.com` shows the sign-in. The address in `ADMIN_OWNER_EMAIL` is the first owner.

To update later: make a backup (below), `git pull`, then the same `up -d --build` command.

### Backups

The `backup` service saves the database and the media volume every night at 03:30 Bangladesh time, checks
the result and keeps 14 days of them in the Docker volume `deshbujhi_backups`. The first one is made
as soon as it starts. `docker compose ... ps backup` shows it as unhealthy when the newest good backup is
over 26 hours old. Make one by hand before every update, with the same `-f` files as above:

```sh
docker compose -f infra/compose.yaml -f infra/compose.prod.yaml --env-file infra/.env \
  exec backup sh /opt/backup/backup.sh once
```

Restoring, and trying a restore: `docs/runbooks/restore.md`. Never run `docker compose down -v` on the server:
it deletes the data and the backups.

### One hostname

To start on a single name, such as a subdomain of another site, add `-f infra/compose.one.yaml` after
`compose.prod.yaml` and set every `*_HOST` in `infra/.env` to that name. The website and the API then
share the root, the admin panel lives under `/admin`, pictures under `/media`, and the error tracker
is left out until it has an address of its own. The app is built with
`-Pdeshbujhi.apiBaseUrl=https://<name>/`.

### Sharing a server

When another project on the server already holds ports 80 and 443, add `-f infra/compose.shared.yaml`
after the two compose files and set `EDGE_BIND` in `infra/.env`, for example `172.17.0.1:8480`.
Our Caddy then opens no public port and answers plain HTTP on that address. The web server in front
keeps the certificates: give it one site for all our hostnames that passes every request on unchanged,
for Caddy `reverse_proxy 172.17.0.1:8480`. Nothing else of the other project changes.

## 5. Google sign-in

In Google Cloud Console, under the Web client, add to **Authorized JavaScript origins**:
`https://admin.deshbujhi.com` and `https://deshbujhi.com`. The client ID goes into
`GOOGLE_CLIENT_ID` in `infra/.env` and into the app build (section 8). The client secret is not used anywhere.

## 6. The error tracker (GlitchTip)

1. Open `https://errors.deshbujhi.com` and register. The first person to register owns it; after that registration is closed.
2. Create an organisation, and in it three projects: `api` (platform Go), `android` (Android) and `admin` (JavaScript).
3. Each project shows a DSN. Put them here and start again:
   - `api`: `API_SENTRY_DSN` in `infra/.env`. Replace the host with `glitchtip:8000` and `https` with `http`, because the API reaches it inside Docker.
   - `admin`: `ADMIN_SENTRY_DSN` in `infra/.env`.
   - `android`: the app build, section 8.

Without a DSN nothing is sent and everything else works as before.

## 7. Push notifications

1. In the Firebase console, add the Android app `com.smartlab.deshbujhi` and download `google-services.json` to `android/app/`.
2. Under Project settings, Service accounts, make a new private key and save it on the server as `infra/secrets/firebase-service-account.json`.
3. Let the API read it, and nobody else change it: `chmod 644 infra/secrets/firebase-service-account.json`. The API runs as a user without rights of its own.
4. Keep `FIREBASE_CREDENTIALS_FILE=/secrets/firebase-service-account.json` in `infra/.env`.

Both files stay out of Git. Without the key the server still runs; pushes are saved and wait.

What goes out: the one-off pushes and messages written in the admin panel, a duel invite, a new level, thanks for a report that fixed a question, and the evening warning before a streak ends. Nobody gets more than two a day. The daily reminder is set by the app on the phone itself and needs no server.

## 8. The Android release

Make the upload key once and keep it and its passwords somewhere safe. If it is lost, uploads stop until Google resets it.

```sh
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Put `upload.jks` in the `android/` folder and tell the build about it in `android/keystore.properties`. Neither file goes into Git:

```properties
storeFile=upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

Build the bundle with the live addresses:

```sh
cd android
./gradlew :app:bundleRelease \
  -Pdeshbujhi.apiBaseUrl=https://api.deshbujhi.com/ \
  -Pdeshbujhi.googleWebClientId=<the Web client ID> \
  -Pdeshbujhi.sentryDsn=<the DSN of the android project>
```

The file to upload is `android/app/build/outputs/bundle/release/app-release.aab`.
For the next version, raise `appVersionName` in `android/app/build.gradle.kts`; the version code follows from it.

### Links that open the app

Play Console shows the SHA-256 fingerprint of the app signing key under Setup, App signing.
Put it in `CERT_FINGERPRINTS` in `infra/.env` and start the server again. From then on links such as
`https://deshbujhi.app/d/K7P4Q2` open the app directly. Until then Android asks which app to use.

### Play Console

- Privacy policy: `https://deshbujhi.com/privacy/`
- Account deletion: `https://deshbujhi.com/delete-account/`
- Data safety: account identifiers, e-mail address and name (Google sign-in), app activity, crash logs and device identifiers; no advertising, nothing sold, data can be deleted, data is encrypted in transit.
- Content rating 13+. Declare that the app is not a government app; the sources are listed at `https://deshbujhi.com/sources/`.
- Reviewer note: the app can be played as a guest, no account is needed to review it.
- New personal developer accounts need a closed test with 12 testers for 14 days before production.

## 9. Not set up yet

- A copy of the backups off the server. They are on the same disk as the database, so losing the server loses both.
  The storage has to be chosen first; `infra/backup/offsite.sh.example` tells how to connect it.
  Keep `infra/.env` and `infra/secrets/` somewhere safe too: they are in no backup.
- Alerts when a backup fails. For now, look at `docker compose ... ps backup` and its logs.
- Server metrics (Prometheus and Grafana) and an outside uptime check.
- Uploading the bundle to Play from CI. Bundles are built and uploaded by hand.
