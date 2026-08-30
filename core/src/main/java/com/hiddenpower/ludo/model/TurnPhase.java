package com.hiddenpower.ludo.model;

/**
 * Phases within a single turn's state machine.
 */
public enum TurnPhase {
    BEFORE_ROLL, DICE_ROLL, AFTER_ROLL, MOVEMENT, MOVE_EXECUTION, CAPTURE_CHECK, TURN_END
}
