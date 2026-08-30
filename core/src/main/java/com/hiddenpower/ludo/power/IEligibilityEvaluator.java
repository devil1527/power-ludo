package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Player;

/**
 * Evaluates power eligibility against the current game state.
 * <p>
 * The evaluator operates generically on the condition tree defined in
 * {@link EligibilityRules} — no power names are ever referenced.
 */
public interface IEligibilityEvaluator {

    /**
     * Determines whether the given power's eligibility conditions are currently met.
     *
     * @param power     the power definition to evaluate
     * @param state     the current game state
     * @param activator the player attempting to activate the power
     * @return true if all eligibility conditions are satisfied
     */
    boolean isEligible(PowerDefinition power, GameState state, Player activator);

    /**
     * Determines whether the given power can never again become eligible in any
     * reachable future game state.
     * <p>
     * This uses conservative heuristics: false positives (marking a usable power
     * as permanently unusable) are forbidden. False negatives (leaving a truly
     * dead power as temporarily unavailable) are acceptable.
     *
     * @param power     the power definition to evaluate
     * @param state     the current game state
     * @param activator the player who owns the power
     * @return true only if it is provably impossible for this power to become eligible again
     */
    boolean isPermanentlyUnusable(PowerDefinition power, GameState state, Player activator);
}
