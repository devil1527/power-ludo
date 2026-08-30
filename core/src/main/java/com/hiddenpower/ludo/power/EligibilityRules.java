package com.hiddenpower.ludo.power;

/**
 * Wraps the root of an eligibility condition tree.
 * <p>
 * The tree uses AND/OR/NOT compound operators to compose leaf conditions.
 * The Power_Engine evaluates this tree against the current game state to determine
 * whether a power may be activated.
 * </p>
 */
public class EligibilityRules {

    private ConditionNode root;

    /** No-arg constructor for JSON deserialization. */
    public EligibilityRules() {
    }

    public EligibilityRules(ConditionNode root) {
        this.root = root;
    }

    public ConditionNode getRoot() {
        return root;
    }

    public void setRoot(ConditionNode root) {
        this.root = root;
    }

    @Override
    public String toString() {
        return "EligibilityRules{" +
                "root=" + root +
                '}';
    }
}
