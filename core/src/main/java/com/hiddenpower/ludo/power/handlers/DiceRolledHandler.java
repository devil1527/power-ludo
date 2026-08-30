package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.TurnState;
import com.hiddenpower.ludo.power.ConditionHandler;
import com.hiddenpower.ludo.power.LeafCondition;

/**
 * Evaluates DICE_ROLLED condition.
 * <p>
 * Checks if the current turn's dice result is greater than 0 (i.e., the dice
 * has been rolled this turn).
 * <p>
 * No parameters required.
 */
public class DiceRolledHandler implements ConditionHandler {

    @Override
    public boolean evaluate(LeafCondition condition, GameState state, Player activator) {
        TurnState turnState = state.getCurrentTurn();
        return turnState != null && turnState.getDiceResult() > 0;
    }
}
