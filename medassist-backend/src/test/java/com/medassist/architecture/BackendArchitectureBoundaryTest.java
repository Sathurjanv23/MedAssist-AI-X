package com.medassist.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Enforces backend layered package boundaries across com.medassist modules:
 * <ul>
 *   <li>Controllers must not directly depend on persistence repositories.</li>
 *   <li>Common shared utilities must not import feature-domain packages.</li>
 *   <li>Repositories must not depend on controllers or web layers.</li>
 *   <li>DTOs must not depend on controllers, services, or repositories.</li>
 * </ul>
 */
class BackendArchitectureBoundaryTest {

    private static final Path MAIN_JAVA_ROOT = Path.of("src", "main", "java", "com", "medassist");
    private static final Pattern IMPORT_PATTERN = Pattern.compile("^import\\s+(?:static\\s+)?([\\w.]+);", Pattern.MULTILINE);
    private static final Set<String> DOMAIN_PACKAGES = Set.of(
            "com.medassist.admin.",
            "com.medassist.ai.",
            "com.medassist.auth.",
            "com.medassist.doctor.",
            "com.medassist.health.",
            "com.medassist.medicine.",
            "com.medassist.report.",
            "com.medassist.user."
    );

    @Test
    void controllersMustNotImportRepositories() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFilesIn(MAIN_JAVA_ROOT)) {
            if (!file.getFileName().toString().endsWith("Controller.java")) {
                continue;
            }
            for (String imp : importsOf(file)) {
                if (imp.contains(".repository.") || imp.endsWith("Repository")) {
                    violations.add(relative(file) + " -> " + imp);
                }
            }
        }
        assertTrue(violations.isEmpty(), "Controller -> Repository violations: " + violations);
    }

    @Test
    void commonPackageMustNotImportDomainPackages() throws IOException {
        Path commonRoot = MAIN_JAVA_ROOT.resolve("common");
        List<String> violations = new ArrayList<>();
        for (Path file : javaFilesIn(commonRoot)) {
            for (String imp : importsOf(file)) {
                for (String domain : DOMAIN_PACKAGES) {
                    if (imp.startsWith(domain)) {
                        violations.add(relative(file) + " -> " + imp);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "Common -> Domain violations: " + violations);
    }

    @Test
    void repositoriesMustNotImportControllersOrServices() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFilesIn(MAIN_JAVA_ROOT)) {
            if (!file.getFileName().toString().endsWith("Repository.java")) {
                continue;
            }
            for (String imp : importsOf(file)) {
                if (imp.contains(".controller.") || imp.contains(".service.")) {
                    violations.add(relative(file) + " -> " + imp);
                }
            }
        }
        assertTrue(violations.isEmpty(), "Repository -> Controller/Service violations: " + violations);
    }

    @Test
    void dtosMustNotImportControllersServicesOrRepositories() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFilesIn(MAIN_JAVA_ROOT)) {
            if (!relative(file).contains("/dto/")) {
                continue;
            }
            for (String imp : importsOf(file)) {
                if (imp.contains(".controller.") || imp.contains(".service.") || imp.contains(".repository.")) {
                    violations.add(relative(file) + " -> " + imp);
                }
            }
        }
        assertTrue(violations.isEmpty(), "DTO -> Controller/Service/Repository violations: " + violations);
    }

    private static List<Path> javaFilesIn(Path root) throws IOException {
        if (!Files.exists(root)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.walk(root)) {
            return stream.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    private static List<String> importsOf(Path file) throws IOException {
        String content = Files.readString(file);
        Matcher matcher = IMPORT_PATTERN.matcher(content);
        List<String> imports = new ArrayList<>();
        while (matcher.find()) {
            imports.add(matcher.group(1));
        }
        return imports;
    }

    private static String relative(Path file) {
        return MAIN_JAVA_ROOT.relativize(file).toString().replace('\\', '/');
    }
}
