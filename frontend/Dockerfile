# The UniPass web app (passenger and staff screens). Same tree as Dockerfile.logview, without the
# log-only mode. Inside the compose network it listens on 3000 and is published on the host as 3000.
# https://nextjs.org/docs/app/building-your-application/deploying

FROM node:24-alpine
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# API_URL is where the server container answers; the browser only ever calls the web origin (Next.js rewrites).
ARG API_URL=http://server:8080
ARG NEXT_PUBLIC_API_BASE_PATH=/api/v1
ARG NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN=unipass.local
ENV API_URL=$API_URL \
    NEXT_PUBLIC_API_BASE_PATH=$NEXT_PUBLIC_API_BASE_PATH \
    NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN=$NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN

RUN npm run build

EXPOSE 3000
# Render sets PORT (default 10000). Local compose still uses 3000 via EXPOSE / publish.
CMD ["sh", "-c", "exec npm start -- --hostname 0.0.0.0 --port \"${PORT:-3000}\""]
