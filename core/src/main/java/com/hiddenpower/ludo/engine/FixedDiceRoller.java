package com.hiddenpower.ludo.engine;

import java.util.NoSuchElementException;

/**
 * Deterministic dice roller that returns a predetermined sequence of results.
 * Useful for testing scenarios where dice outcomes must be controlled.
 *
 * <p>Throws {@link NoSuchElementException} if {@link #roll()} is called after
 * all predetermined values have been exhausted.</p>
 */
public class FixedDiceRoller implements IDiceRoller {

    private final int[] values;
    private int index;

    /**
     * Creates a fixed dice roller with the given sequence of results.
     *
     * @param values the predetermined dice results to return in order
     * @throws IllegalArgumentException if values is empty or contains values outside [1, 6]
     */
    public FixedDiceRoller(int... values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("FixedDiceRoller requires at least one value");
        }
        for (int v : values) {
            if (v < 1 || v > 6) {
                throw new IllegalArgumentException(
                        "Dice value must be between 1 and 6 inclusive, got: " + v);
            }
        }
        this.values = values.clone();
        this.index = 0;
    }

    @Override
    public int roll() {
        if (index >= values.length) {
            throw new NoSuchElementException(
                    "FixedDiceRoller exhausted: all " + values.length + " values have been consumed");
        }
        return values[index++];
    }

    /**
     * Returns how many rolls remain before exhaustion.
     *
     * @return the number of unconsumed values
     */
    public int remaining() {
        return values.length - index;
    }

    /**
     * Resets the roller back to the beginning of the sequence.
     */
    public void reset() {
        this.index = 0;
    }
}
