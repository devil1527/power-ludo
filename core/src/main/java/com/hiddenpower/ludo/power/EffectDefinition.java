package com.hiddenpower.ludo.power;

import java.util.ArrayList;
import java.util.List;

/**
 * Defines the effect of a power as an ordered list of actions to execute upon activation.
 */
public class EffectDefinition {

    private List<EffectAction> actions;

    /** No-arg constructor for JSON deserialization. */
    public EffectDefinition() {
        this.actions = new ArrayList<>();
    }

    public EffectDefinition(List<EffectAction> actions) {
        this.actions = actions != null ? actions : new ArrayList<>();
    }

    public List<EffectAction> getActions() {
        return actions;
    }

    public void setActions(List<EffectAction> actions) {
        this.actions = actions != null ? actions : new ArrayList<>();
    }

    @Override
    public String toString() {
        return "EffectDefinition{" +
                "actions=" + actions +
                '}';
    }
}
