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

FROM nginxinc/nginx-unprivileged:1.30.6-alpine@sha256:f5116ed4606f3eb015dd4a8e28cb9b351476dc0ad4bc6e9f93b19cec130cdf03 AS production
COPY deploy/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=static-build /app/dist/ /usr/share/nginx/html/
