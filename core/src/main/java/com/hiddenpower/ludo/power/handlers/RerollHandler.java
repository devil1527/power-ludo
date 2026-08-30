package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.TurnState;
import com.hiddenpower.ludo.power.EffectAction;
import com.hiddenpower.ludo.power.EffectResult;
import com.hiddenpower.ludo.power.IEffectActionHandler;

import java.util.Collections;
import java.util.Random;

/**
 * Handler for REROLL effect action.
 * Replaces the current dice result with a new random value [1, 6].
 * <p>
 * This handler does not require a target piece (target may be null).
 * Params:
 * - (none required; uses random generation)
 */
public class RerollHandler implements IEffectActionHandler {

    private final Random random;

    /**
     * Creates a RerollHandler with a default Random instance.
     */
    public RerollHandler() {
        this.random = new Random();
    }

    /**
     * Creates a RerollHandler with a specific Random for deterministic testing.
     *
     * @param random the random instance to use
     */
    public RerollHandler(Random random) {
        this.random = random != null ? random : new Random();
    }

    @Override
    public EffectResult execute(EffectAction action, GameState state, Player activator, Piece target) {
        TurnState turn = state.getCurrentTurn();
        if (turn == null) {
            return EffectResult.failure("No current turn state for REROLL");
        }

        int newDiceResult = random.nextInt(6) + 1; // [1, 6]
        turn.setDiceResult(newDiceResult);

        return EffectResult.success(Collections.emptyList());
    }
}
