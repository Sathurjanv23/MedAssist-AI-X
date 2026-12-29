package com.medassist;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies core backend package-boundary invariants without external dependencies.
 */
@DisplayName("Backend Package Boundary Tests")
class BackendPackageBoundaryTest {

    private static final Path MAIN_JAVA_ROOT = Path.of("src", "main", "java", "com", "medassist");

    @Test
    @DisplayName("Controllers must not import repository packages directly")
    void controllersMustNotImportRepositories() throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN_JAVA_ROOT)) {
            files.filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .forEach(path -> {
                        try {
                            List<String> lines = Files.readAllLines(path);
                            for (int i = 0; i < lines.size(); i++) {
                                String line = lines.get(i).trim();
                                if (line.startsWith("import ") && line.contains(".repository.")) {
                                    violations.add(MAIN_JAVA_ROOT.relativize(path) + ":" + (i + 1) + " -> " + line);
                                }
                            }
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        assertThat(violations)
                .as("Controllers should delegate to services instead of importing repositories directly")
                .isEmpty();
    }

    @Test
    @DisplayName("Common package must not depend on domain modules")
    void commonPackageMustNotDependOnDomainModules() throws IOException {
        Path commonRoot = MAIN_JAVA_ROOT.resolve("common");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(commonRoot)) {
            files.filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            List<String> lines = Files.readAllLines(path);
                            for (int i = 0; i < lines.size(); i++) {
                                String line = lines.get(i).trim();
                                if (line.startsWith("import com.medassist.")
                                        && !line.startsWith("import com.medassist.common.")) {
                                    violations.add(MAIN_JAVA_ROOT.relativize(path) + ":" + (i + 1) + " -> " + line);
                                }
                            }
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        assertThat(violations)
                .as("com.medassist.common.* must remain independent of feature modules")
                .isEmpty();
    }
}
