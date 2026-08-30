package com.hiddenpower.ludo.integration;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Task 20.4: Offline verification. The game must make no network calls.
 * Scans production source for networking imports.
 * <p>Validates: Requirements 16.5</p>
 */
class OfflineTest {

    private static final String[] FORBIDDEN = {
        "java.net.", "java.net.URL", "java.net.Socket", "javax.net.",
        "okhttp", "retrofit", "org.apache.http", "java.net.http"
    };

    @Test
    void productionSourceHasNoNetworkingImports() throws IOException {
        Path base = Path.of("src/main/java");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(base)) {
            List<Path> javaFiles = paths.filter(f -> f.toString().endsWith(".java")).toList();
            for (Path f : javaFiles) {
                for (String line : Files.readAllLines(f)) {
                    String t = line.trim();
                    if (!t.startsWith("import ")) continue;
                    for (String bad : FORBIDDEN) {
                        if (t.contains(bad)) {
                            violations.add(f + " -> " + t);
                        }
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
                "Production code must have no networking imports. Violations: " + violations);
    }
}
