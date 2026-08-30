package com.hiddenpower.ludo.power;

/**
 * Validates a single {@link PowerDefinition} for required fields and value constraints.
 *
 * <p>Validation checks:
 * <ul>
 *   <li>name: required, non-null, non-empty</li>
 *   <li>category: required, must be a valid {@link com.hiddenpower.ludo.model.PowerCategory}</li>
 *   <li>timing_window: required, must be a valid {@link com.hiddenpower.ludo.model.TimingWindow}</li>
 *   <li>target_rules: required, non-null</li>
 *   <li>eligibility_rules: required, non-null</li>
 *   <li>effect: required, non-null, must have at least one action</li>
 *   <li>duration: must be &gt;= 0</li>
 *   <li>usage_limit: must be &gt;= 0</li>
 *   <li>reveal_behavior: required, non-null</li>
 * </ul>
 *
 * @see PowerDefinition
 */
public class PowerValidator {

    /**
     * Validates a single PowerDefinition.
     *
     * @param definition the PowerDefinition to validate
     * @return null if valid, or an error message describing the first invalid field
     */
    public String validate(PowerDefinition definition) {
        if (definition == null) {
            return "PowerDefinition is null";
        }

        // name: required, non-null, non-empty
        if (definition.getName() == null || definition.getName().trim().isEmpty()) {
            return "Field 'name' is required and must be non-empty";
        }

        // category: required, must be a valid PowerCategory enum value
        if (definition.getCategory() == null) {
            return "Field 'category' is required and must be one of: ATTACK, DEFENSE, MOVEMENT, CONTROL, UTILITY";
        }

        // timing_window: required, must be a valid TimingWindow enum value
        if (definition.getTimingWindow() == null) {
            return "Field 'timing_window' is required and must be one of: BEFORE_ROLL, AFTER_ROLL, INSTEAD_OF_MOVE";
        }

        // target_rules: required, non-null
        if (definition.getTargetRules() == null) {
            return "Field 'target_rules' is required and must not be null";
        }

        // eligibility_rules: required, non-null
        if (definition.getEligibilityRules() == null) {
            return "Field 'eligibility_rules' is required and must not be null";
        }

        // effect: required, non-null, must have at least one action
        if (definition.getEffect() == null) {
            return "Field 'effect' is required and must not be null";
        }
        if (definition.getEffect().getActions() == null || definition.getEffect().getActions().isEmpty()) {
            return "Field 'effect' must contain at least one action";
        }

        // duration: must be >= 0
        if (definition.getDuration() < 0) {
            return "Field 'duration' must be >= 0, got: " + definition.getDuration();
        }

        // usage_limit: must be >= 0
        if (definition.getUsageLimit() < 0) {
            return "Field 'usage_limit' must be >= 0, got: " + definition.getUsageLimit();
        }

        // reveal_behavior: required, non-null
        if (definition.getRevealBehavior() == null) {
            return "Field 'reveal_behavior' is required and must not be null";
        }

        return null; // Valid
    }
}
