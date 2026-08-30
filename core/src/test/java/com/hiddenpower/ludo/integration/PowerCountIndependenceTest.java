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
 * Property 27: Power-count independence.
 * <p>The GameEngine and PowerEngine (and all engine-layer source) must never
 * reference any power by name. Adding/removing powers is a pure data change.</p>
 * <p>Validates: Requirements 8.6</p>
 */
class PowerCountIndependenceTest {

    private static final String[] POWER_NAMES = {
        "Teleport", "Shield", "Magnet", "Double_Move",
        "Blast", "Ghost", "Dice_Swap", "Reverse"
    };

    // Engine + power framework source dirs that must be power-name-agnostic.
    private static final String[] ENGINE_DIRS = {
        "src/main/java/com/hiddenpower/ludo/engine",
        "src/main/java/com/hiddenpower/ludo/power"
    };

    @Test
    void engineSourceNeverReferencesAnyPowerByName() throws IOException {
        List<String> violations = new ArrayList<>();
        for (String dir : ENGINE_DIRS) {
            Path base = Path.of(dir);
            if (!Files.exists(base)) continue;
            try (Stream<Path> paths = Files.walk(base)) {
                List<Path> javaFiles = paths.filter(f -> f.toString().endsWith(".java")).toList();
                for (Path f : javaFiles) {
                    String src = Files.readString(f);
                    for (String name : POWER_NAMES) {
                        // Look for the name as a quoted string literal (engine referencing a power).
                        if (src.contains("\"" + name + "\"")) {
                            violations.add(f + " references power name literal: " + name);
                        }
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
                "Engine source must not reference any power by name. Violations: " + violations);
    }
}
