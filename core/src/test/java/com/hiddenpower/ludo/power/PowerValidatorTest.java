package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TargetType;
import com.hiddenpower.ludo.model.TimingWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PowerValidator}.
 *
 * Tests cover field-specific validation error messages for each required field
 * and constraint.
 */
class PowerValidatorTest {

    private PowerValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PowerValidator();
    }

    @Test
    void validate_validDefinition_returnsNull() {
        PowerDefinition valid = createValidDefinition();
        assertNull(validator.validate(valid));
    }

    @Test
    void validate_nullDefinition_returnsError() {
        String error = validator.validate(null);
        assertNotNull(error);
        assertTrue(error.contains("null"));
    }

    @Test
    void validate_nullName_returnsNameError() {
        PowerDefinition def = createValidDefinition();
        def.setName(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("name"));
    }

    @Test
    void validate_emptyName_returnsNameError() {
        PowerDefinition def = createValidDefinition();
        def.setName("");
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("name"));
    }

    @Test
    void validate_blankName_returnsNameError() {
        PowerDefinition def = createValidDefinition();
        def.setName("   ");
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("name"));
    }

    @Test
    void validate_nullCategory_returnsCategoryError() {
        PowerDefinition def = createValidDefinition();
        def.setCategory(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("category"));
    }

    @Test
    void validate_nullTimingWindow_returnsTimingWindowError() {
        PowerDefinition def = createValidDefinition();
        def.setTimingWindow(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("timing_window"));
    }

    @Test
    void validate_nullTargetRules_returnsTargetRulesError() {
        PowerDefinition def = createValidDefinition();
        def.setTargetRules(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("target_rules"));
    }

    @Test
    void validate_nullEligibilityRules_returnsEligibilityRulesError() {
        PowerDefinition def = createValidDefinition();
        def.setEligibilityRules(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("eligibility_rules"));
    }

    @Test
    void validate_nullEffect_returnsEffectError() {
        PowerDefinition def = createValidDefinition();
        def.setEffect(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("effect"));
    }

    @Test
    void validate_emptyActions_returnsEffectError() {
        PowerDefinition def = createValidDefinition();
        def.setEffect(new EffectDefinition(Collections.emptyList()));
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("effect"));
        assertTrue(error.contains("action"));
    }

    @Test
    void validate_negativeDuration_returnsDurationError() {
        PowerDefinition def = createValidDefinition();
        def.setDuration(-1);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("duration"));
    }

    @Test
    void validate_negativeUsageLimit_returnsUsageLimitError() {
        PowerDefinition def = createValidDefinition();
        def.setUsageLimit(-5);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("usage_limit"));
    }

    @Test
    void validate_nullRevealBehavior_returnsRevealBehaviorError() {
        PowerDefinition def = createValidDefinition();
        def.setRevealBehavior(null);
        String error = validator.validate(def);
        assertNotNull(error);
        assertTrue(error.contains("reveal_behavior"));
    }

    @Test
    void validate_zeroDuration_isValid() {
        PowerDefinition def = createValidDefinition();
        def.setDuration(0);
        assertNull(validator.validate(def));
    }

    @Test
    void validate_zeroUsageLimit_isValid() {
        PowerDefinition def = createValidDefinition();
        def.setUsageLimit(0);
        assertNull(validator.validate(def));
    }

    // ========== Helper ==========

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
}
