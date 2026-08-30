package com.hiddenpower.ludo.engine;

/**
 * Abstraction for dice rolling, allowing injectable implementations
 * for both production randomness and deterministic testing.
 */
public interface IDiceRoller {

    /**
     * Rolls a single six-sided die.
     *
     * @return an integer in the inclusive range [1, 6]
     */
    int roll();
}
