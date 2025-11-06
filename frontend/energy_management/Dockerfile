# Build stage
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
# If Vite: npm run build -> dist
# If CRA: npm run build -> build
ARG BUILD_DIR=dist
RUN npm run build

# Runtime stage
FROM nginx:stable-alpine
# Copy custom nginx conf that supports SPA routing
COPY nginx.conf /etc/nginx/conf.d/default.conf
# Adjust BUILD_DIR if your build outputs to "build"
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]