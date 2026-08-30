package com.hiddenpower.ludo.power;

import java.util.HashMap;
import java.util.Map;

/**
 * A single action within an effect definition.
 * <p>
 * Each action has a type (MOVE_TO, PROTECT, PULL, PUSH_BACK, SEND_HOME, REROLL, etc.),
 * a target selector (SELF, OPPONENT, NONE), and type-specific parameters.
 * </p>
 */
public class EffectAction {

    private String type;
    private String target;
    private Map<String, Object> params;

    /** No-arg constructor for JSON deserialization. */
    public EffectAction() {
        this.params = new HashMap<>();
    }

    public EffectAction(String type, String target, Map<String, Object> params) {
        this.type = type;
        this.target = target;
        this.params = params != null ? params : new HashMap<>();
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params != null ? params : new HashMap<>();
    }

    @Override
    public String toString() {
        return "EffectAction{" +
                "type='" + type + '\'' +
                ", target='" + target + '\'' +
                ", params=" + params +
                '}';
    }
}
