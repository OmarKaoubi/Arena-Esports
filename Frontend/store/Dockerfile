# ---------- Étape 1 : construire l'application Angular ----------
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json .npmrc ./
RUN npm ci
COPY . .
# production : boutique seule ; platform : avec les autres microservices (docker-compose.platform.yml)
ARG CONFIGURATION=production
RUN npx ng build --configuration $CONFIGURATION

# ---------- Étape 2 : servir les fichiers avec nginx ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
