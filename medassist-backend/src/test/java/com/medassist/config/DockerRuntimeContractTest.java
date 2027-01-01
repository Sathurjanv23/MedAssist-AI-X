package com.medassist.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Verifies backend Docker runtime contracts (Java 21 LTS, non-root user, healthcheck, UTC timezone).
 */
class DockerRuntimeContractTest {

    @Test
    void backendDockerfileEnforcesJava21LtsAndNonRootRuntime() throws IOException {
        String dockerfile = Files.readString(Path.of("Dockerfile"));
        assertTrue(dockerfile.contains("FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder"),
                "Builder stage must use Maven 3.9 + Temurin 21 LTS");
        assertTrue(dockerfile.contains("FROM eclipse-temurin:21-jre-alpine AS runtime"),
                "Runtime stage must use Temurin JRE 21 LTS");
        assertFalse(dockerfile.contains("temurin-24") || dockerfile.contains("temurin-27"),
                "Dockerfile must not use non-LTS JDK releases");
        assertTrue(dockerfile.contains("USER medassist"), "Container must run as non-root user");
        assertTrue(dockerfile.contains("HEALTHCHECK "), "Container must declare a HEALTHCHECK");
        assertTrue(dockerfile.contains("ENV TZ=UTC"), "Container should standardize UTC timezone");
    }
}
