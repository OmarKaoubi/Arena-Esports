# Image d'exécution : l'application est compilée avant (npm run build, voir README) puis servie par nginx.
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY dist/nexusplay/browser /usr/share/nginx/html
