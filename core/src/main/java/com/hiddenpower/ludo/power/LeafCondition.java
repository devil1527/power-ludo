package com.hiddenpower.ludo.power;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A leaf condition node representing a single, type-specific eligibility check.
 *
 * <p>The {@code type} field identifies which condition handler evaluates this node
 * (e.g., PLAYER_HAS_PIECE, OPPONENT_HAS_PIECE, DICE_ROLLED, NOT_LAST_REMAINING_PIECE,
 * PROXIMITY). The {@code params} map holds type-specific parameters such as location,
 * exclude, withinCells, etc.
 *
 * <p>New condition types are added by implementing a single handler — no changes
 * to this class or the evaluator's core logic are required.
 */
public class LeafCondition extends ConditionNode {

    private String type;
    private Map<String, Object> params;

    /**
     * No-arg constructor for JSON deserialization.
     */
    public LeafCondition() {
        super();
        this.params = new HashMap<>();
    }

    /**
     * Creates a leaf condition with the given type and parameters.
     *
     * @param type   the condition type identifier (e.g., "PLAYER_HAS_PIECE")
     * @param params type-specific parameters
     */
    public LeafCondition(String type, Map<String, Object> params) {
        super();
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.params = new HashMap<>(Objects.requireNonNull(params, "params must not be null"));
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params;
    }

    @Override
    public String toString() {
        return "LeafCondition{" +
                "type='" + type + '\'' +
                ", params=" + params +
                '}';
    }
}
