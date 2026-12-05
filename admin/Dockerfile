# Builds the admin panel into a small image that runs the Next.js standalone server.
FROM node:26-alpine AS build
WORKDIR /src/admin
RUN corepack enable

COPY admin/package.json admin/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile

COPY admin/ ./

# Values the browser needs are fixed at build time.
ARG NEXT_PUBLIC_GOOGLE_CLIENT_ID=""
ARG NEXT_PUBLIC_ENVIRONMENT="Production"
ENV NEXT_PUBLIC_GOOGLE_CLIENT_ID=$NEXT_PUBLIC_GOOGLE_CLIENT_ID \
    NEXT_PUBLIC_ENVIRONMENT=$NEXT_PUBLIC_ENVIRONMENT \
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
