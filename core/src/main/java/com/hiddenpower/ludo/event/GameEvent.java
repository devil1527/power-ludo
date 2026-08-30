package com.hiddenpower.ludo.event;

/**
 * Base class for all game events dispatched through the EventBus.
 */
public abstract class GameEvent {
    private final long timestamp;

    protected GameEvent() {
        this.timestamp = System.currentTimeMillis();
    }

    public long getTimestamp() {
        return timestamp;
    }
}
