package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.TargetType;

/**
 * Defines what kind of piece a power targets and an optional condition filter
 * for narrowing valid targets.
 */
public class TargetRules {

    private TargetType targetType;
    private ConditionNode filter;

    /** No-arg constructor for JSON deserialization. */
    public TargetRules() {
    }

    public TargetRules(TargetType targetType, ConditionNode filter) {
        this.targetType = targetType;
        this.filter = filter;
    }

    public TargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(TargetType targetType) {
        this.targetType = targetType;
    }

    /**
     * Returns the compound condition tree used to filter valid targets.
     * May be null if no additional filtering is needed beyond targetType.
     */
    public ConditionNode getFilter() {
        return filter;
    }

    public void setFilter(ConditionNode filter) {
        this.filter = filter;
    }

    @Override
    public String toString() {
        return "TargetRules{" +
                "targetType=" + targetType +
                ", filter=" + filter +
                '}';
    }
}
