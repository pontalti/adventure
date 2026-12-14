# syntax=docker/dockerfile:1

# Spring Boot backend image. Used by docker-compose.yml in this folder (backend + RustFS)
# and by the docker-compose.yml of the frontend (adventureWeb), which builds it from here.

# ---------- build ----------
FROM maven:3-eclipse-temurin-25-alpine AS build
WORKDIR /workspace

COPY . .

# Full build with tests (unit, slice, end-to-end and ArchUnit). The RustFS test is
# skipped here, as there is no Docker inside the build.
# The cache mount keeps ~/.m2 between builds, so dependencies download once.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp clean verify

# ---------- runtime ----------
FROM eclipse-temurin:25-jre-alpine
LABEL maintainer="Gustavo Pontalti"

# Remote debugging on 8000; suspend=n so the container starts without a client.
ENV JAVA_TOOL_OPTIONS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:8000"

WORKDIR /app
COPY --from=build /workspace/adventure-bootstrap/target/adventure.jar adventure.jar
EXPOSE 8080 8000
CMD ["java", "-jar", "adventure.jar"]
