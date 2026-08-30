package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;

/**
 * Interface for resolving power effects against the game state.
 * <p>
 * Implementations execute the ordered list of EffectActions from a PowerDefinition's
 * EffectDefinition, validate board constraints, and return a composite result.
 */
public interface IEffectResolver {

    /**
     * Resolves the effect of a power activation.
     *
     * @param power     the power definition whose effect to resolve
     * @param state     the current game state (may be mutated on success)
     * @param activator the player who activated the power
     * @param target    the target piece (may be null for targetless powers)
     * @return result indicating success/failure with affected pieces
     */
    EffectResult resolve(PowerDefinition power, GameState state, Player activator, Piece target);
}
