# ---------- Étape 1 : construire l'application Angular ----------
FROM node:22-slim AS build
WORKDIR /app
COPY package*.json .npmrc ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
# production : boutique seule ; platform : avec les autres microservices (docker-compose.platform.yml)
ARG CONFIGURATION=production
RUN npx ng build --configuration $CONFIGURATION

# ---------- Étape 2 : servir les fichiers avec nginx ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
