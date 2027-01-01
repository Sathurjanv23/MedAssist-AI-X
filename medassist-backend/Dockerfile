# syntax=docker/dockerfile:1.7

# ─────────────────────────────────────────────────────────────────────────────
# Stage 1: Build — Maven 3.9 + Temurin JDK 21 LTS (reproducible dependency cache)
# ─────────────────────────────────────────────────────────────────────────────
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder

WORKDIR /build

COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp package -DskipTests && \
    cp target/medassist-backend-*.jar target/app.jar

# ─────────────────────────────────────────────────────────────────────────────
# Stage 2: Runtime — minimal Temurin JRE 21 LTS image
# ─────────────────────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

LABEL org.opencontainers.image.title="MedAssist AI X Backend" \
      org.opencontainers.image.description="Spring Boot healthcare platform backend (Java 21 LTS runtime)" \
      org.opencontainers.image.source="https://github.com/Sathurjanv23/MedAssist-AI-X"

ENV TZ=UTC

RUN addgroup -S medassist && adduser -S medassist -G medassist

WORKDIR /app

COPY --from=builder --chown=medassist:medassist /build/target/app.jar /app/app.jar

USER medassist

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget -qO- --timeout=5 http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:+UseG1GC", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "/app/app.jar"]
