package com.hiddenpower.ludo.power;

/**
 * Abstract base class for all condition tree nodes.
 *
 * <p>The condition tree is a generic, data-driven structure evaluated by a registry
 * of condition handlers. No power names are ever referenced in the condition system.
 * New condition types are added by implementing a single handler.
 *
 * <p>Subclasses:
 * <ul>
 *   <li>{@link CompoundCondition} — AND, OR, NOT logical operators with child nodes</li>
 *   <li>{@link LeafCondition} — terminal condition with a type string and parameter map</li>
 * </ul>
 */
public abstract class ConditionNode {

    /**
     * No-arg constructor for JSON deserialization.
     */
    protected ConditionNode() {
    }
}
