FROM node:24.22.3-bookworm-slim AS development

WORKDIR /app
RUN chown node:node /app
USER node

COPY --chown=node:node frontend/package*.json ./
RUN npm ci

COPY --chown=node:node frontend/ .
COPY data/presidency-scores.stage-2.json data/presidency-assessments.stage-2.json data/historical-events.stage-1.json /data/
EXPOSE 5173
CMD ["npm", "run", "dev", "--", "--host", "0.0.0.0"]

FROM development AS static-build
RUN npm run build

FROM ghcr.io/nginx/nginx-unprivileged:1.30.8-alpine@sha256:00dd7b9d89a7683b2681184cbaa9535aa98d93d3a138ddd9ad323a16f000e35c AS production
USER 0
RUN apk add --no-cache 'zlib>=1.4-r0'
USER 101
COPY deploy/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=static-build /app/dist/ /usr/share/nginx/html/
