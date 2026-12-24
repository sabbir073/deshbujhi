# Builds the admin panel into a small image that runs the Next.js standalone server.
FROM node:26-alpine AS build
WORKDIR /src/admin
# Node no longer ships corepack, so pnpm is installed by name.
RUN npm install -g pnpm@11.9.0

COPY admin/package.json admin/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile

COPY admin/ ./

# Values the browser needs are fixed at build time.
ARG NEXT_PUBLIC_GOOGLE_CLIENT_ID=""
ARG NEXT_PUBLIC_ENVIRONMENT="Production"
ARG NEXT_PUBLIC_SENTRY_DSN=""
# Shows the sign-in by e-mail alone. Only where the API has ADMIN_DEV_LOGIN on.
ARG NEXT_PUBLIC_DEV_LOGIN=""
# "/admin" where the panel shares one address with the website. Empty on its own address.
ARG NEXT_PUBLIC_BASE_PATH=""
ENV NEXT_PUBLIC_GOOGLE_CLIENT_ID=$NEXT_PUBLIC_GOOGLE_CLIENT_ID \
    NEXT_PUBLIC_ENVIRONMENT=$NEXT_PUBLIC_ENVIRONMENT \
    NEXT_PUBLIC_SENTRY_DSN=$NEXT_PUBLIC_SENTRY_DSN \
    NEXT_PUBLIC_DEV_LOGIN=$NEXT_PUBLIC_DEV_LOGIN \
    NEXT_PUBLIC_BASE_PATH=$NEXT_PUBLIC_BASE_PATH \
    NEXT_TELEMETRY_DISABLED=1
RUN pnpm build

FROM node:26-alpine
WORKDIR /app
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    PORT=3000 \
    HOSTNAME=0.0.0.0

COPY --from=build /src/admin/.next/standalone ./
COPY --from=build /src/admin/.next/static ./.next/static
COPY --from=build /src/admin/public ./public

USER node
EXPOSE 3000
CMD ["node", "server.js"]
