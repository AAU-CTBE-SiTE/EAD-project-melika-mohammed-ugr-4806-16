# Build from this folder:
#   docker build --build-arg VITE_API_BASE_URL=http://localhost:8080 frontend

# Stage 1: Node checks the types and builds the files into dist.
FROM node:24-alpine AS build
WORKDIR /src
# The package files come first, so the libraries are installed again only when they change.
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Vite writes this address into the JavaScript files, and everyone can read those. Never pass a secret here.
ARG VITE_API_BASE_URL
RUN npm run build

# Stage 2: the final image has only nginx and the built files. This nginx runs as a normal user, not as root.
FROM nginxinc/nginx-unprivileged:1.30-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/dist /usr/share/nginx/html
# A normal user may not use port 80, so this nginx uses 8080.
EXPOSE 8080
