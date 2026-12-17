FROM node:24-bookworm-slim AS frontend
WORKDIR /build/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm test -- --maxWorkers=1 && npm run build

FROM maven:3.9.9-eclipse-temurin-21 AS backend
WORKDIR /build
COPY backend/ backend/
COPY inference/colab/vision_batch.ipynb inference/colab/vision_batch.ipynb
RUN rm -rf backend/src/main/resources/static
COPY --from=frontend /build/frontend/dist/ backend/src/main/resources/static/
RUN mvn -B -ntp -f backend/pom.xml clean verify

FROM eclipse-temurin:21-jre-jammy
RUN groupadd --gid 10001 parking && useradd --uid 10001 --gid parking parking \
    && mkdir -p /app /var/data/media && chown -R parking:parking /app /var/data
WORKDIR /app
COPY --from=backend /build/backend/target/smart-parking-0.0.1-SNAPSHOT.jar /app/parking.jar
USER parking
ENV SPRING_PROFILES_ACTIVE=postgres,production
EXPOSE 8080
ENTRYPOINT ["java", "-ea", "-jar", "/app/parking.jar"]
