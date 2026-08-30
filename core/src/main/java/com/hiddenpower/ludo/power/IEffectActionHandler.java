package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;

/**
 * Strategy interface for executing a single effect action type.
 * <p>
 * Each action type (MOVE_TO, PROTECT, PULL, PUSH_BACK, SEND_HOME, REROLL)
 * is implemented as a handler registered with the {@link EffectHandlerRegistry}.
 * No handler may identify powers by name — they operate purely on action parameters.
 */
public interface IEffectActionHandler {

    /**
     * Executes a single effect action against the game state.
     *
     * @param action    the effect action definition with type-specific params
     * @param state     the current game state
     * @param activator the player who activated the power
     * @param target    the target piece (may be null for targetless actions like REROLL)
     * @return the result of executing this action
     */
    EffectResult execute(EffectAction action, GameState state, Player activator, Piece target);
}
