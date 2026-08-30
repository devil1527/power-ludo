package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.PowerCategory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PowerSelectionLogic.
 *
 * Covers: tasks 13.1, 13.2, 13.3
 */
class PowerSelectionLogicTest {

    private PowerDefinition attackPower;
    private PowerDefinition defensePower;
    private PowerDefinition movementPower;
    private PowerDefinition attack2Power;
    private PowerDefinition controlPower;
    private List<PowerDefinition> pool;
    private PowerSelectionLogic logic;

    @BeforeEach
    void setUp() {
        attackPower = makePower("Blast", PowerCategory.ATTACK);
        defensePower = makePower("Shield", PowerCategory.DEFENSE);
        movementPower = makePower("Teleport", PowerCategory.MOVEMENT);
        attack2Power = makePower("Reverse", PowerCategory.ATTACK);
        controlPower = makePower("Freeze", PowerCategory.CONTROL);
        pool = List.of(attackPower, defensePower, movementPower, attack2Power, controlPower);
        logic = new PowerSelectionLogic(pool);
    }

    // ========== Construction ==========

    @Test
    void constructorRejectsNullPool() {
        assertThrows(IllegalArgumentException.class,
                () -> new PowerSelectionLogic(null));
    }

    @Test
    void constructorRejectsEmptyPool() {
        assertThrows(IllegalArgumentException.class,
                () -> new PowerSelectionLogic(List.of()));
    }

    @Test
    void initialStateHasNoSelections() {
        assertNull(logic.getFirstSelection());
        assertNull(logic.getSecondSelection());
        assertFalse(logic.isConfirmable());
    }

    // ========== First selection ==========

    @Test
    void selectFirstAcceptsValidPower() {
        assertTrue(logic.selectFirst(attackPower));
        assertEquals(attackPower, logic.getFirstSelection());
    }

    @Test
    void selectFirstRejectsNull() {
        assertFalse(logic.selectFirst(null));
        assertNull(logic.getFirstSelection());
    }

    @Test
    void selectFirstRejectsPowerNotInPool() {
        PowerDefinition notInPool = makePower("Unknown", PowerCategory.UTILITY);
        assertFalse(logic.selectFirst(notInPool));
    }

    // ========== Second selection ==========

    @Test
    void selectSecondAcceptsDifferentCategory() {
        logic.selectFirst(attackPower);
        assertTrue(logic.selectSecond(defensePower));
        assertEquals(defensePower, logic.getSecondSelection());
    }

    @Test
    void selectSecondRejectsSameCategory() {
        logic.selectFirst(attackPower);
        assertFalse(logic.selectSecond(attack2Power));
        assertNull(logic.getSecondSelection());
    }

    @Test
    void selectSecondRejectsWithoutFirstSelection() {
        assertFalse(logic.selectSecond(defensePower));
    }

    @Test
    void selectSecondRejectsNull() {
        logic.selectFirst(attackPower);
        assertFalse(logic.selectSecond(null));
    }

    // ========== Different-category enforcement ==========

    @Test
    void isValidPairReturnsTrueForDifferentCategories() {
        assertTrue(logic.isValidPair(attackPower, defensePower));
        assertTrue(logic.isValidPair(attackPower, movementPower));
        assertTrue(logic.isValidPair(defensePower, controlPower));
    }

    @Test
    void isValidPairReturnsFalseForSameCategory() {
        assertFalse(logic.isValidPair(attackPower, attack2Power));
    }

    @Test
    void isValidPairReturnsFalseForNulls() {
        assertFalse(logic.isValidPair(null, attackPower));
        assertFalse(logic.isValidPair(attackPower, null));
        assertFalse(logic.isValidPair(null, null));
    }

    // ========== Category disabling ==========

    @Test
    void getAvailableForSecondSelectionExcludesSameCategory() {
        logic.selectFirst(attackPower);

        List<PowerDefinition> available = logic.getAvailableForSecondSelection();
        assertFalse(available.contains(attackPower), "Selected power excluded");
        assertFalse(available.contains(attack2Power), "Same-category power excluded");
        assertTrue(available.contains(defensePower), "Different category available");
        assertTrue(available.contains(movementPower), "Different category available");
        assertTrue(available.contains(controlPower), "Different category available");
    }

    @Test
    void getAvailableForSecondSelectionReturnsAllBeforeFirstSelection() {
        List<PowerDefinition> available = logic.getAvailableForSecondSelection();
        assertEquals(5, available.size());
    }

    @Test
    void deselectFirstRestoresAllCategories() {
        logic.selectFirst(attackPower);

        // Verify disabled
        assertFalse(logic.getAvailableForSecondSelection().contains(attack2Power));

        // Deselect
        logic.deselectFirst();

        // All should be available
        List<PowerDefinition> available = logic.getAvailableForSecondSelection();
        assertEquals(5, available.size());
        assertNull(logic.getFirstSelection());
    }

    @Test
    void deselectFirstWithSecondSelectionPromotesSecondToFirst() {
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);

        logic.deselectFirst();

        assertEquals(defensePower, logic.getFirstSelection());
        assertNull(logic.getSecondSelection());
    }

    @Test
    void deselectSecondClearsSecondSelection() {
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);

        logic.deselectSecond();

        assertEquals(attackPower, logic.getFirstSelection());
        assertNull(logic.getSecondSelection());
    }

    @Test
    void getDisabledPowersReturnsSameCategoryExcludingSelected() {
        logic.selectFirst(attackPower);

        List<PowerDefinition> disabled = logic.getDisabledPowers();
        assertEquals(1, disabled.size());
        assertTrue(disabled.contains(attack2Power));
        assertFalse(disabled.contains(attackPower));
    }

    @Test
    void getDisabledPowersReturnsEmptyWhenNoSelection() {
        assertTrue(logic.getDisabledPowers().isEmpty());
    }

    // ========== Confirmability ==========

    @Test
    void isConfirmableWithValidPair() {
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);
        assertTrue(logic.isConfirmable());
    }

    @Test
    void isNotConfirmableWithOnlyFirstSelection() {
        logic.selectFirst(attackPower);
        assertFalse(logic.isConfirmable());
    }

    @Test
    void isNotConfirmableWithNoSelection() {
        assertFalse(logic.isConfirmable());
    }

    // ========== Confirm ==========

    @Test
    void confirmReturnsPowerInstances() {
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);

        PowerInstance[] result = logic.confirm();
        assertNotNull(result);
        assertEquals(2, result.length);
        assertEquals(attackPower, result[0].getDefinition());
        assertEquals(defensePower, result[1].getDefinition());
    }

    @Test
    void confirmReturnsNullWhenNotConfirmable() {
        logic.selectFirst(attackPower);
        assertNull(logic.confirm());
    }

    // ========== Reset ==========

    @Test
    void resetClearsAllSelections() {
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);

        logic.reset();

        assertNull(logic.getFirstSelection());
        assertNull(logic.getSecondSelection());
        assertFalse(logic.isConfirmable());
    }

    // ========== Changing first selection clears invalid second ==========

    @Test
    void changingFirstSelectionClearsInvalidSecond() {
        // Select attack + defense (valid)
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);

        // Change first to defense category → second (defense) becomes same category
        logic.selectFirst(defensePower);
        assertNull(logic.getSecondSelection(),
                "Second selection should be cleared if it becomes same-category as new first");
    }

    @Test
    void changingFirstSelectionKeepsValidSecond() {
        // Select attack + defense (valid)
        logic.selectFirst(attackPower);
        logic.selectSecond(defensePower);

        // Change first to movement → second (defense) is still different
        logic.selectFirst(movementPower);
        assertEquals(defensePower, logic.getSecondSelection(),
                "Second selection should remain if it's still a different category");
    }

    // ========== Helper ==========

    private static PowerDefinition makePower(String name, PowerCategory category) {
        PowerDefinition pd = new PowerDefinition();
        pd.setName(name);
        pd.setCategory(category);
        return pd;
    }
}
