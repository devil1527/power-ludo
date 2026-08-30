package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerSelectionLogic;

import net.jqwik.api.*;
import net.jqwik.api.Tuple.Tuple2;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for power selection constraints.
 *
 * <p><b>Validates: Requirements 2.2, 2.6, 14.1, 14.3, 14.4</b></p>
 */
@Tag("Feature: hidden-powers-ludo, Property 6: Power selection different-category constraint")
@Tag("Feature: hidden-powers-ludo, Property 7: Category disabling during selection")
class PowerSelectionProperties {

    // ========== Property 6: Power selection different-category constraint ==========

    /**
     * Property 6: For any pair of PowerDefinitions selected by a single Player,
     * the Power_Engine SHALL accept the selection if and only if the two powers
     * belong to different Power_Categories.
     *
     * <p><b>Validates: Requirements 2.2, 14.1</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 6: Power selection different-category constraint")
    void selectionValidIfAndOnlyIfDifferentCategories(
            @ForAll("powerCategoryPairs") Tuple2<PowerCategory, PowerCategory> categoryPair) {

        PowerCategory cat1 = categoryPair.get1();
        PowerCategory cat2 = categoryPair.get2();

        PowerDefinition first = makePower("Power1", cat1);
        PowerDefinition second = makePower("Power2", cat2);

        List<PowerDefinition> pool = List.of(first, second);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        boolean expectedValid = (cat1 != cat2);
        assertEquals(expectedValid, logic.isValidPair(first, second),
                "Pair (" + cat1 + ", " + cat2 + ") should be "
                        + (expectedValid ? "valid" : "invalid"));
    }

    /**
     * Property 6 (selection flow): For any pair of powers from the same category,
     * selectSecond should be rejected.
     *
     * <p><b>Validates: Requirements 2.2, 14.1</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 6: Power selection different-category constraint")
    void selectSecondRejectsWhenSameCategory(@ForAll("powerCategories") PowerCategory category) {

        PowerDefinition first = makePower("First", category);
        PowerDefinition second = makePower("Second", category);
        // Need at least one power from a different category to have a valid pool
        PowerCategory otherCategory = getDifferentCategory(category);
        PowerDefinition third = makePower("Third", otherCategory);

        List<PowerDefinition> pool = List.of(first, second, third);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        assertTrue(logic.selectFirst(first), "selectFirst should succeed");
        assertFalse(logic.selectSecond(second),
                "selectSecond should be rejected for same category " + category);
    }

    /**
     * Property 6 (selection flow): For any pair of powers from different categories,
     * selectSecond should be accepted.
     *
     * <p><b>Validates: Requirements 2.2, 14.1</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 6: Power selection different-category constraint")
    void selectSecondAcceptsWhenDifferentCategory(
            @ForAll("distinctCategoryPairs") Tuple2<PowerCategory, PowerCategory> categoryPair) {

        PowerCategory cat1 = categoryPair.get1();
        PowerCategory cat2 = categoryPair.get2();

        PowerDefinition first = makePower("First", cat1);
        PowerDefinition second = makePower("Second", cat2);

        List<PowerDefinition> pool = List.of(first, second);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        assertTrue(logic.selectFirst(first), "selectFirst should succeed");
        assertTrue(logic.selectSecond(second),
                "selectSecond should be accepted for different categories (" + cat1 + ", " + cat2 + ")");
        assertTrue(logic.isConfirmable(), "Selection should be confirmable");
    }

    /**
     * Property 6 (explicit examples): ATTACK+DEFENSE → valid, ATTACK+MOVEMENT → valid,
     * DEFENSE+DEFENSE → invalid, MOVEMENT+MOVEMENT → invalid
     *
     * <p><b>Validates: Requirements 2.2, 14.1</b></p>
     */
    @Example
    @Tag("Feature: hidden-powers-ludo, Property 6: Power selection different-category constraint")
    void explicitCategoryPairExamples() {
        PowerDefinition attack = makePower("Attack1", PowerCategory.ATTACK);
        PowerDefinition defense = makePower("Defense1", PowerCategory.DEFENSE);
        PowerDefinition movement = makePower("Movement1", PowerCategory.MOVEMENT);
        PowerDefinition defense2 = makePower("Defense2", PowerCategory.DEFENSE);
        PowerDefinition movement2 = makePower("Movement2", PowerCategory.MOVEMENT);

        List<PowerDefinition> pool = List.of(attack, defense, movement, defense2, movement2);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        // ATTACK + DEFENSE → valid
        assertTrue(logic.isValidPair(attack, defense));
        // ATTACK + MOVEMENT → valid
        assertTrue(logic.isValidPair(attack, movement));
        // DEFENSE + DEFENSE → invalid
        assertFalse(logic.isValidPair(defense, defense2));
        // MOVEMENT + MOVEMENT → invalid
        assertFalse(logic.isValidPair(movement, movement2));
    }

    // ========== Property 7: Category disabling during selection ==========

    /**
     * Property 7: For any Player's first power selection from a given Power_Category,
     * the Power_Engine SHALL disable all other powers in that same category for the
     * second selection.
     *
     * <p><b>Validates: Requirements 2.6, 14.3, 14.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 7: Category disabling during selection")
    void afterFirstSelectionSameCategoryDisabled(@ForAll("powerCategories") PowerCategory category) {

        // Create multiple powers in the same category + one from a different category
        PowerDefinition selected = makePower("Selected", category);
        PowerDefinition sameCategory = makePower("SameCategory", category);
        PowerCategory otherCat = getDifferentCategory(category);
        PowerDefinition different = makePower("Different", otherCat);

        List<PowerDefinition> pool = List.of(selected, sameCategory, different);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        // Before any selection, all are available
        List<PowerDefinition> availableBefore = logic.getAvailableForSecondSelection();
        assertEquals(3, availableBefore.size(),
                "Before first selection, all powers should be available");

        // Select first power
        assertTrue(logic.selectFirst(selected));

        // After first selection, same category powers should be disabled
        List<PowerDefinition> availableAfter = logic.getAvailableForSecondSelection();
        assertFalse(availableAfter.contains(selected),
                "Selected power should not be available for second selection");
        assertFalse(availableAfter.contains(sameCategory),
                "Same-category power '" + sameCategory.getName() + "' should be disabled");
        assertTrue(availableAfter.contains(different),
                "Different-category power should remain available");
    }

    /**
     * Property 7: If the player deselects that first power before confirming,
     * the Power_Engine SHALL re-enable all powers in the previously disabled category.
     *
     * <p><b>Validates: Requirements 2.6, 14.3, 14.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 7: Category disabling during selection")
    void deselectionRestoresCategoryAvailability(@ForAll("powerCategories") PowerCategory category) {

        PowerDefinition selected = makePower("Selected", category);
        PowerDefinition sameCategory = makePower("SameCategory", category);
        PowerCategory otherCat = getDifferentCategory(category);
        PowerDefinition different = makePower("Different", otherCat);

        List<PowerDefinition> pool = List.of(selected, sameCategory, different);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        // Select and then deselect first
        assertTrue(logic.selectFirst(selected));

        // Verify disabled
        List<PowerDefinition> disabledDuring = logic.getAvailableForSecondSelection();
        assertFalse(disabledDuring.contains(sameCategory),
                "Same-category power should be disabled while first is selected");

        // Deselect
        logic.deselectFirst();

        // All should be available again
        List<PowerDefinition> availableAfterDeselect = logic.getAvailableForSecondSelection();
        assertEquals(3, availableAfterDeselect.size(),
                "After deselection, all powers should be re-enabled");
        assertTrue(availableAfterDeselect.contains(sameCategory),
                "Same-category power should be re-enabled after deselection");
    }

    /**
     * Property 7: The disabled powers list contains exactly the same-category powers
     * (excluding the selected one) when a first selection is active.
     *
     * <p><b>Validates: Requirements 2.6, 14.3</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 7: Category disabling during selection")
    void disabledPowersMatchSameCategoryExcludingSelected(@ForAll("powerCategories") PowerCategory category) {

        PowerDefinition p1 = makePower("P1", category);
        PowerDefinition p2 = makePower("P2", category);
        PowerDefinition p3 = makePower("P3", category);
        PowerCategory otherCat = getDifferentCategory(category);
        PowerDefinition different = makePower("Different", otherCat);

        List<PowerDefinition> pool = List.of(p1, p2, p3, different);
        PowerSelectionLogic logic = new PowerSelectionLogic(pool);

        logic.selectFirst(p1);

        List<PowerDefinition> disabled = logic.getDisabledPowers();
        assertEquals(2, disabled.size(),
                "Should disable exactly 2 same-category powers (excluding selected)");
        assertTrue(disabled.contains(p2), "P2 should be disabled");
        assertTrue(disabled.contains(p3), "P3 should be disabled");
        assertFalse(disabled.contains(p1), "Selected power should not be in disabled list");
        assertFalse(disabled.contains(different), "Different-category power should not be disabled");
    }

    // ========== Providers ==========

    @Provide
    Arbitrary<PowerCategory> powerCategories() {
        return Arbitraries.of(PowerCategory.values());
    }

    @Provide
    Arbitrary<Tuple2<PowerCategory, PowerCategory>> powerCategoryPairs() {
        return Arbitraries.of(PowerCategory.values())
                .tuple2();
    }

    @Provide
    Arbitrary<Tuple2<PowerCategory, PowerCategory>> distinctCategoryPairs() {
        return Arbitraries.of(PowerCategory.values())
                .tuple2()
                .filter(pair -> pair.get1() != pair.get2());
    }

    // ========== Helper Methods ==========

    private static PowerDefinition makePower(String name, PowerCategory category) {
        PowerDefinition pd = new PowerDefinition();
        pd.setName(name);
        pd.setCategory(category);
        return pd;
    }

    private static PowerCategory getDifferentCategory(PowerCategory category) {
        for (PowerCategory c : PowerCategory.values()) {
            if (c != category) {
                return c;
            }
        }
        throw new IllegalStateException("No different category found");
    }
}
