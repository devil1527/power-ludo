package com.hiddenpower.ludo.power;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry mapping effect action type strings to their handler implementations.
 * <p>
 * One handler per action type. New action types are added by registering a handler
 * — no existing code needs modification.
 */
public class EffectHandlerRegistry {

    private final Map<String, IEffectActionHandler> handlers = new HashMap<>();

    /**
     * Registers a handler for the given action type.
     *
     * @param actionType the action type string (e.g., "MOVE_TO", "PROTECT")
     * @param handler    the handler implementation
     */
    public void register(String actionType, IEffectActionHandler handler) {
        if (actionType == null || actionType.isBlank()) {
            throw new IllegalArgumentException("actionType must not be null or blank");
        }
        if (handler == null) {
            throw new IllegalArgumentException("handler must not be null");
        }
        handlers.put(actionType, handler);
    }

    /**
     * Returns the handler registered for the given action type, or null if none.
     */
    public IEffectActionHandler getHandler(String actionType) {
        return handlers.get(actionType);
    }

    /**
     * Returns true if a handler is registered for the given action type.
     */
    public boolean hasHandler(String actionType) {
        return handlers.containsKey(actionType);
    }
}
