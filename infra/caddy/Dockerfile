# Caddy with the public website inside. Built from the root of the repository:
#   docker build -f infra/caddy/Dockerfile .
FROM node:26-alpine AS web
WORKDIR /src/web
# Node no longer ships corepack, so pnpm is installed by name.
RUN npm install -g pnpm@11.9.0
COPY web/package.json web/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile
COPY web/ ./

# What the pages say about us. None of it is secret.
ARG PUBLISHER=""
ARG SUPPORT_EMAIL=""
ARG SITE_URL=""
ARG GOOGLE_CLIENT_ID=""
ARG CERT_FINGERPRINTS=""
ENV PUBLISHER=$PUBLISHER \
    SUPPORT_EMAIL=$SUPPORT_EMAIL \
    SITE_URL=$SITE_URL \
    GOOGLE_CLIENT_ID=$GOOGLE_CLIENT_ID \
    CERT_FINGERPRINTS=$CERT_FINGERPRINTS
RUN pnpm test && pnpm build

FROM caddy:2-alpine
# Caddyfile.one puts everything on a single hostname.
ARG CADDYFILE=Caddyfile.prod
COPY infra/caddy/${CADDYFILE} /etc/caddy/Caddyfile
COPY --from=web /src/web/dist /srv/web
