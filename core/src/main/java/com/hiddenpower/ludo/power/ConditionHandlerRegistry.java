package com.hiddenpower.ludo.power;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry of condition handlers keyed by condition type string.
 * <p>
 * Provides extensibility: new condition types are supported by registering a new
 * {@link ConditionHandler} — no modifications to the evaluator core are required.
 */
public class ConditionHandlerRegistry {

    private final Map<String, ConditionHandler> handlers = new HashMap<>();

    /**
     * Registers a handler for the given condition type.
     *
     * @param conditionType the condition type identifier (e.g., "PLAYER_HAS_PIECE")
     * @param handler       the handler implementation
     */
    public void register(String conditionType, ConditionHandler handler) {
        if (conditionType == null || conditionType.isBlank()) {
            throw new IllegalArgumentException("conditionType must not be null or blank");
        }
        if (handler == null) {
            throw new IllegalArgumentException("handler must not be null");
        }
        handlers.put(conditionType, handler);
    }

    /**
     * Retrieves the handler for the given condition type.
     *
     * @param conditionType the condition type identifier
     * @return the registered handler, or null if no handler is registered for this type
     */
    public ConditionHandler getHandler(String conditionType) {
        return handlers.get(conditionType);
    }

    /**
     * Returns true if a handler is registered for the given condition type.
     *
     * @param conditionType the condition type identifier
     * @return true if registered
     */
    public boolean hasHandler(String conditionType) {
        return handlers.containsKey(conditionType);
    }
}
