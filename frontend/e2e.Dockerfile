# syntax=docker/dockerfile:1
# Serves the built application for the end-to-end tests, with the API behind /api
FROM node:24-alpine

WORKDIR /app

COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund

COPY index.html vite.config.ts tsconfig.json tsconfig.app.json tsconfig.node.json ./
COPY public ./public
COPY src ./src
RUN npx vite build

EXPOSE 4173

CMD ["npx", "vite", "preview", "--host", "--port", "4173", "--strictPort"]
