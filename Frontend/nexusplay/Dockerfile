# Étape 1 : visuels officiels des jeux, téléchargés chez les éditeurs (absents du dépôt, voir Documentation/ASSETS.md).
# Sans Internet, la construction réussit quand même : le site affiche alors ses propres dessins.
FROM node:22-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY scripts ./scripts
RUN node scripts/fetch-game-assets.mjs
# Étape 2 : application Angular
COPY . .
RUN npx ng build

# Étape 3 : fichiers servis par nginx
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/nexusplay/browser /usr/share/nginx/html
EXPOSE 80
