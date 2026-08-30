package com.hiddenpower.ludo.power;

/**
 * Result of a power activation attempt.
 * <p>
 * Either success (all prerequisites passed, power consumed, effect to be applied)
 * or denied (with a reason and the availability status that caused denial).
 */
public class ActivationResult {

    private final boolean success;
    private final String denialReason;
    private final PowerAvailability availabilityStatus;

    private ActivationResult(boolean success, String denialReason, PowerAvailability availabilityStatus) {
        this.success = success;
        this.denialReason = denialReason;
        this.availabilityStatus = availabilityStatus;
    }

    /**
     * Creates a successful activation result.
     */
    public static ActivationResult success() {
        return new ActivationResult(true, null, null);
    }

    /**
     * Creates a denied activation result with reason and availability status.
     *
     * @param reason       human-readable denial reason
     * @param availability the availability status that caused denial
     */
    public static ActivationResult denied(String reason, PowerAvailability availability) {
        return new ActivationResult(false, reason, availability);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getDenialReason() {
        return denialReason;
    }

    public PowerAvailability getAvailabilityStatus() {
        return availabilityStatus;
    }

    @Override
    public String toString() {
        if (success) {
            return "ActivationResult{SUCCESS}";
        }
        return "ActivationResult{DENIED: " + denialReason + ", status=" + availabilityStatus + "}";
    }
}
