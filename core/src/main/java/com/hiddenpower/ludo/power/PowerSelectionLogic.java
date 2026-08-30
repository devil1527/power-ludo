package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.PowerCategory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handles the power selection rules for a single player.
 * <p>
 * Core rules:
 * <ul>
 *   <li>Each player selects exactly 2 powers from different PowerCategories</li>
 *   <li>After selecting the first power, all other powers in the same category are disabled</li>
 *   <li>Deselecting the first power re-enables all categories</li>
 * </ul>
 * <p>
 * This class contains pure logic with no rendering dependencies.
 */
public class PowerSelectionLogic {

    private final List<PowerDefinition> availablePowers;
    private PowerDefinition firstSelection;
    private PowerDefinition secondSelection;

    /**
     * Creates a new PowerSelectionLogic with the given available powers.
     *
     * @param availablePowers the pool of powers to choose from
     * @throws IllegalArgumentException if availablePowers is null or empty
     */
    public PowerSelectionLogic(List<PowerDefinition> availablePowers) {
        if (availablePowers == null || availablePowers.isEmpty()) {
            throw new IllegalArgumentException("availablePowers must not be null or empty");
        }
        this.availablePowers = Collections.unmodifiableList(new ArrayList<>(availablePowers));
        this.firstSelection = null;
        this.secondSelection = null;
    }

    /**
     * Attempts to select the first power.
     *
     * @param power the power to select
     * @return true if selection was accepted, false if invalid
     */
    public boolean selectFirst(PowerDefinition power) {
        if (power == null || !availablePowers.contains(power)) {
            return false;
        }
        this.firstSelection = power;
        // If second selection is now invalid (same category), clear it
        if (secondSelection != null && !isValidPair(firstSelection, secondSelection)) {
            this.secondSelection = null;
        }
        return true;
    }

    /**
     * Attempts to select the second power. Enforces different-category constraint.
     *
     * @param power the power to select
     * @return true if selection was accepted, false if invalid (same category or not available)
     */
    public boolean selectSecond(PowerDefinition power) {
        if (power == null || !availablePowers.contains(power)) {
            return false;
        }
        if (firstSelection == null) {
            return false;
        }
        if (!isValidPair(firstSelection, power)) {
            return false;
        }
        this.secondSelection = power;
        return true;
    }

    /**
     * Deselects the first power. If a second selection exists, it moves to first slot.
     */
    public void deselectFirst() {
        if (secondSelection != null) {
            this.firstSelection = secondSelection;
            this.secondSelection = null;
        } else {
            this.firstSelection = null;
        }
    }

    /**
     * Deselects the second power.
     */
    public void deselectSecond() {
        this.secondSelection = null;
    }

    /**
     * Checks whether two powers form a valid pair (different categories).
     *
     * @param first  the first power
     * @param second the second power
     * @return true if and only if the two powers belong to different PowerCategories
     */
    public boolean isValidPair(PowerDefinition first, PowerDefinition second) {
        if (first == null || second == null) {
            return false;
        }
        if (first.getCategory() == null || second.getCategory() == null) {
            return false;
        }
        return first.getCategory() != second.getCategory();
    }

    /**
     * Returns the list of powers available for the second selection.
     * If no first selection has been made, returns all available powers.
     * If a first selection exists, excludes powers in the same category.
     *
     * @return list of powers available for second selection
     */
    public List<PowerDefinition> getAvailableForSecondSelection() {
        if (firstSelection == null) {
            return new ArrayList<>(availablePowers);
        }
        PowerCategory disabledCategory = firstSelection.getCategory();
        List<PowerDefinition> result = new ArrayList<>();
        for (PowerDefinition power : availablePowers) {
            if (power.getCategory() != disabledCategory) {
                result.add(power);
            }
        }
        return result;
    }

    /**
     * Returns the list of disabled powers (same category as first selection).
     * If no first selection, returns empty list.
     *
     * @return list of powers that are disabled due to category constraint
     */
    public List<PowerDefinition> getDisabledPowers() {
        if (firstSelection == null) {
            return Collections.emptyList();
        }
        PowerCategory disabledCategory = firstSelection.getCategory();
        List<PowerDefinition> result = new ArrayList<>();
        for (PowerDefinition power : availablePowers) {
            if (power.getCategory() == disabledCategory && power != firstSelection) {
                result.add(power);
            }
        }
        return result;
    }

    /**
     * Returns true if both selections are made and form a valid pair.
     *
     * @return true if the selection can be confirmed
     */
    public boolean isConfirmable() {
        return firstSelection != null && secondSelection != null
                && isValidPair(firstSelection, secondSelection);
    }

    /**
     * Confirms the selection and returns PowerInstances for the two chosen powers.
     *
     * @return array of exactly 2 PowerInstances, or null if selection is not confirmable
     */
    public PowerInstance[] confirm() {
        if (!isConfirmable()) {
            return null;
        }
        return new PowerInstance[]{
                new PowerInstance(firstSelection),
                new PowerInstance(secondSelection)
        };
    }

    /**
     * Returns the full list of available powers.
     */
    public List<PowerDefinition> getAvailablePowers() {
        return availablePowers;
    }

    /**
     * Returns the current first selection, or null if none.
     */
    public PowerDefinition getFirstSelection() {
        return firstSelection;
    }

    /**
     * Returns the current second selection, or null if none.
     */
    public PowerDefinition getSecondSelection() {
        return secondSelection;
    }

    /**
     * Resets all selections to null.
     */
    public void reset() {
        this.firstSelection = null;
        this.secondSelection = null;
    }
}
