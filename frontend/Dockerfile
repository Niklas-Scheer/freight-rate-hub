FROM nginx:1.28-alpine
COPY frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY frontend/index.html frontend/styles.css frontend/app.js /usr/share/nginx/html/
COPY frontend/fixtures /usr/share/nginx/html/fixtures
COPY samples /usr/share/nginx/html/samples
EXPOSE 8080
