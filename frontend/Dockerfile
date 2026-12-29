FROM node:22-slim AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:stable-alpine
# The nginx image writes the environment variables in the templates when it starts
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /build/dist/trackflow-frontend/browser /usr/share/nginx/html
ENV GATEWAY_URL=http://gateway:8083
EXPOSE 80
