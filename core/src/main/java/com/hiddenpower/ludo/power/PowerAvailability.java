package com.hiddenpower.ludo.power;

/**
 * Availability status of a power for a given player at a given moment.
 * <p>
 * Re-evaluated whenever the timing window changes within a turn.
 */
public enum PowerAvailability {
    /** Power can be activated right now. */
    AVAILABLE,
    /** Power's timing window does not match the current turn phase. */
    UNAVAILABLE_WRONG_PHASE,
    /** Power's eligibility condition is not currently satisfied. */
    UNAVAILABLE_CONDITION_UNMET,
    /** Power has already been consumed (used) this match. */
    CONSUMED,
    /** Power can never become eligible again in any reachable future state. */
    PERMANENTLY_UNUSABLE
}
