package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Player;

/**
 * Strategy interface for evaluating a single leaf condition type.
 * <p>
 * Each condition type (PLAYER_HAS_PIECE, OPPONENT_HAS_PIECE, DICE_ROLLED, etc.)
 * is handled by a dedicated implementation registered with the
 * {@link ConditionHandlerRegistry}. New condition types are added by implementing
 * this interface — no changes to the evaluator's core logic are required.
 */
public interface ConditionHandler {

    /**
     * Evaluates a leaf condition against the current game state.
     *
     * @param condition the leaf condition node with type-specific parameters
     * @param state     the current game state
     * @param activator the player attempting to activate the power
     * @return true if the condition is satisfied
     */
    boolean evaluate(LeafCondition condition, GameState state, Player activator);
}
