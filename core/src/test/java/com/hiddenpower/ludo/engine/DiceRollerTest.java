package com.hiddenpower.ludo.engine;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for IDiceRoller implementations.
 */
class DiceRollerTest {

    // --- FixedDiceRoller tests ---

    @Test
    void fixedRoller_returnsValuesInOrder() {
        FixedDiceRoller roller = new FixedDiceRoller(1, 3, 5, 2);

        assertEquals(1, roller.roll());
        assertEquals(3, roller.roll());
        assertEquals(5, roller.roll());
        assertEquals(2, roller.roll());
    }

    @Test
    void fixedRoller_throwsWhenExhausted() {
        FixedDiceRoller roller = new FixedDiceRoller(4);
        roller.roll(); // consume the only value

        assertThrows(NoSuchElementException.class, roller::roll);
    }

    @Test
    void fixedRoller_remainingDecrementsCorrectly() {
        FixedDiceRoller roller = new FixedDiceRoller(1, 2, 3);

        assertEquals(3, roller.remaining());
        roller.roll();
        assertEquals(2, roller.remaining());
        roller.roll();
        assertEquals(1, roller.remaining());
        roller.roll();
        assertEquals(0, roller.remaining());
    }

    @Test
    void fixedRoller_resetRestartsSequence() {
        FixedDiceRoller roller = new FixedDiceRoller(6, 4, 2);
        roller.roll();
        roller.roll();

        roller.reset();

        assertEquals(3, roller.remaining());
        assertEquals(6, roller.roll());
    }

    @Test
    void fixedRoller_rejectsEmptyValues() {
        assertThrows(IllegalArgumentException.class, () -> new FixedDiceRoller());
    }

    @Test
    void fixedRoller_rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new FixedDiceRoller(null));
    }

    @Test
    void fixedRoller_rejectsValueBelowRange() {
        assertThrows(IllegalArgumentException.class, () -> new FixedDiceRoller(0));
    }

    @Test
    void fixedRoller_rejectsValueAboveRange() {
        assertThrows(IllegalArgumentException.class, () -> new FixedDiceRoller(7));
    }

    @Test
    void fixedRoller_singleValue() {
        FixedDiceRoller roller = new FixedDiceRoller(6);
        assertEquals(6, roller.roll());
    }

    // --- RandomDiceRoller basic contract test ---

    @Test
    void randomRoller_producesValueInRange() {
        RandomDiceRoller roller = new RandomDiceRoller();
        // Roll many times to increase confidence (property tests will cover this more thoroughly)
        for (int i = 0; i < 100; i++) {
            int result = roller.roll();
            assertTrue(result >= 1 && result <= 6,
                    "Dice result should be in [1,6], got: " + result);
        }
    }
}
