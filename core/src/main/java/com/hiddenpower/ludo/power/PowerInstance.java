package com.hiddenpower.ludo.power;

/**
 * A runtime power bound to a specific player. Wraps a PowerDefinition with
 * lifecycle state: consumed, revealed, and permanently unusable flags.
 */
public class PowerInstance {

    private final PowerDefinition definition;
    private boolean consumed;
    private boolean revealed;
    private boolean permanentlyUnusable;

    /**
     * Creates a new PowerInstance wrapping the given definition.
     * All lifecycle flags default to false.
     *
     * @param definition the power's data-driven definition
     */
    public PowerInstance(PowerDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("definition must not be null");
        }
        this.definition = definition;
        this.consumed = false;
        this.revealed = false;
        this.permanentlyUnusable = false;
    }

    public PowerDefinition getDefinition() {
        return definition;
    }

    public boolean isConsumed() {
        return consumed;
    }

    public void setConsumed(boolean consumed) {
        this.consumed = consumed;
    }

    public boolean isRevealed() {
        return revealed;
    }

    public void setRevealed(boolean revealed) {
        this.revealed = revealed;
    }

    public boolean isPermanentlyUnusable() {
        return permanentlyUnusable;
    }

    public void setPermanentlyUnusable(boolean permanentlyUnusable) {
        this.permanentlyUnusable = permanentlyUnusable;
    }

    @Override
    public String toString() {
        return "PowerInstance{" +
                "definition=" + (definition != null ? definition.getName() : "null") +
                ", consumed=" + consumed +
                ", revealed=" + revealed +
                ", permanentlyUnusable=" + permanentlyUnusable +
                '}';
    }
}
