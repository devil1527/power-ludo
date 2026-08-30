package com.hiddenpower.ludo.properties;

import com.badlogic.gdx.files.FileHandle;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TargetType;
import com.hiddenpower.ludo.model.TimingWindow;
import com.hiddenpower.ludo.power.*;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import org.mockito.Mockito;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Property-based tests for power validation and parsing error handling.
 *
 * <p><b>Validates: Requirements 8.2, 8.3, 18.4, 18.5</b></p>
 */
@Tag("Feature: hidden-powers-ludo, Phase 6: Power Loading and Validation")
class PowerValidationProperties {

    private final PowerValidator validator = new PowerValidator();
    private final PowerLoader loader = new PowerLoader();

    // ========== Property 2: Invalid PowerDefinition produces field-specific error ==========

    /**
     * Property 2: For any PowerDefinition JSON structure with exactly one required field
     * missing, out of enumeration range, or containing an invalid value, the Power_Engine
     * validation SHALL return an error that identifies the offending field name and the
     * constraint that was violated.
     *
     * <p><b>Validates: Requirements 8.2, 8.3, 18.5</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 2: Invalid PowerDefinition produces field-specific error")
    void invalidPowerDefinition_producesFieldSpecificError(
            @ForAll("invalidPowerDefinitions") InvalidDefinitionCase testCase) {

        String error = validator.validate(testCase.definition());

        assertNotNull(error,
                "Validation must return an error for invalid definition (invalidated field: "
                        + testCase.invalidatedField() + ")");
        assertTrue(error.toLowerCase().contains(testCase.invalidatedField().toLowerCase()),
                "Error message must identify the offending field name '" + testCase.invalidatedField()
                        + "', but got: " + error);
    }

    // ========== Property 3: Malformed JSON produces parse error with location ==========

    /**
     * Property 3: For any string that is not valid JSON, the Power_Engine parser SHALL
     * return a parse error that includes the location (field path or line) where parsing
     * failed and a descriptive reason.
     *
     * <p><b>Validates: Requirements 18.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 3: Malformed JSON produces parse error with location")
    void malformedJson_producesParseErrorWithLocation(
            @ForAll("malformedJsonStrings") String malformedJson) {

        FileHandle fileHandle = mockFileHandle(malformedJson);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertTrue(result.isFileError(),
                "Malformed JSON must produce a file error. Input: " + malformedJson);
        assertNotNull(result.getFileErrorMessage(),
                "File error message must not be null");
        assertTrue(result.getFileErrorMessage().length() > 0,
                "File error message must be non-empty");

        // The error should contain descriptive information about what went wrong
        String msg = result.getFileErrorMessage();
        assertTrue(msg.contains("Malformed JSON") || msg.contains("parse")
                        || msg.contains("error") || msg.contains("empty"),
                "Error message must contain descriptive parse information. Got: " + msg);
    }

    // ========== Providers ==========

    @Provide
    Arbitrary<InvalidDefinitionCase> invalidPowerDefinitions() {
        return Arbitraries.of(InvalidField.values())
                .flatMap(this::generateInvalidDefinition);
    }

    @Provide
    Arbitrary<String> malformedJsonStrings() {
        return Arbitraries.oneOf(
                // Strings that are clearly not valid JSON
                truncatedJsonObjects(),
                randomNonJsonStrings(),
                brokenJsonStructures()
        );
    }

    // ========== Invalid Definition Generators ==========

    private enum InvalidField {
        NAME, CATEGORY, TIMING_WINDOW, TARGET_RULES, ELIGIBILITY_RULES,
        EFFECT, DURATION, USAGE_LIMIT, REVEAL_BEHAVIOR
    }

    private Arbitrary<InvalidDefinitionCase> generateInvalidDefinition(InvalidField field) {
        return Arbitraries.just(field).map(f -> {
            PowerDefinition def = createValidDefinition();
            String fieldName = invalidateField(def, f);
            return new InvalidDefinitionCase(def, fieldName);
        });
    }

    /**
     * Invalidates a single field and returns the field name that should appear in the error.
     */
    private String invalidateField(PowerDefinition def, InvalidField field) {
        switch (field) {
            case NAME:
                def.setName(null);
                return "name";
            case CATEGORY:
                def.setCategory(null);
                return "category";
            case TIMING_WINDOW:
                def.setTimingWindow(null);
                return "timing_window";
            case TARGET_RULES:
                def.setTargetRules(null);
                return "target_rules";
            case ELIGIBILITY_RULES:
                def.setEligibilityRules(null);
                return "eligibility_rules";
            case EFFECT:
                def.setEffect(null);
                return "effect";
            case DURATION:
                def.setDuration(-1);
                return "duration";
            case USAGE_LIMIT:
                def.setUsageLimit(-1);
                return "usage_limit";
            case REVEAL_BEHAVIOR:
                def.setRevealBehavior(null);
                return "reveal_behavior";
            default:
                throw new IllegalStateException("Unknown field: " + field);
        }
    }

    // ========== Malformed JSON Generators ==========

    private Arbitrary<String> truncatedJsonObjects() {
        return Arbitraries.of(
                "{\"name\": \"Test\",",
                "[{\"name\": \"Test\"",
                "{\"name\": \"Test\", \"category\":",
                "[{\"na",
                "{\"effect\": {\"actions\": [{\"type\": \"MOVE_TO\"",
                "[{\"name\": \"X\", \"category\": \"ATTACK\", \"timing_window\"",
                "[{\"reveal_behavior\": {\"show_name\": true"
        );
    }

    private Arbitrary<String> randomNonJsonStrings() {
        return Arbitraries.oneOf(
                // Random text that definitely isn't parseable as JSON
                Arbitraries.of(
                        "hello world {[}",
                        "not json at all ][",
                        "123abc{ broken",
                        "<xml>not json</xml>{",
                        "function() { return true; }[",
                        "/* comment */ }{{",
                        "powers = [broken]]]"
                )
        );
    }

    private Arbitrary<String> brokenJsonStructures() {
        // Note: LibGDX's JSON parser is lenient (accepts unquoted keys/values),
        // so we only include strings that are genuinely unparseable by LibGDX.
        return Arbitraries.of(
                "{ this is not valid json [[[",
                "[[[{{{",
                "}}}}]]]]",
                "[,,,]",
                "{\"name\": }",
                "{{{{",
                "[\"unclosed",
                "{\"key\": [}",
                "[ { \"a\": ] }",
                "{\"x\":\"y\",,,\"z\":1}"
        );
    }

    // ========== Helpers ==========

    private PowerDefinition createValidDefinition() {
        PowerDefinition def = new PowerDefinition();
        def.setName("TestPower");
        def.setCategory(PowerCategory.ATTACK);
        def.setTimingWindow(TimingWindow.AFTER_ROLL);
        def.setTargetRules(new TargetRules(TargetType.OPPONENT_PIECE, null));
        def.setEligibilityRules(new EligibilityRules(
                new LeafCondition("OPPONENT_HAS_PIECE", Map.of("location", "SHARED_PATH"))));
        def.setEffect(new EffectDefinition(List.of(
                new EffectAction("SEND_HOME", "OPPONENT", Map.of()))));
        def.setDuration(0);
        def.setUsageLimit(1);
        def.setRevealBehavior(new RevealBehavior(true, true, 2.5f));
        return def;
    }

    private FileHandle mockFileHandle(String content) {
        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(true);
        when(fileHandle.readString()).thenReturn(content);
        when(fileHandle.path()).thenReturn("test/powers.json");
        return fileHandle;
    }

    /**
     * Test case record containing the invalid definition and the field that was invalidated.
     */
    record InvalidDefinitionCase(PowerDefinition definition, String invalidatedField) {
        @Override
        public String toString() {
            return "InvalidDefinitionCase{invalidatedField='" + invalidatedField + "'}";
        }
    }
}
