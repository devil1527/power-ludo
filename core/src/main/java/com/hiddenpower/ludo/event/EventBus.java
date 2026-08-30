package com.hiddenpower.ludo.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Simple synchronous pub-sub event dispatcher for decoupling GameEngine from PowerEngine.
 * <p>
 * Not thread-safe — designed for single-threaded game loop usage.
 */
public class EventBus {

    private final Map<Class<? extends GameEvent>, List<Consumer<? extends GameEvent>>> listeners = new HashMap<>();

    /**
     * Register a listener for a specific event type.
     *
     * @param eventType the class of the event to listen for
     * @param listener  the consumer to invoke when the event is published
     * @param <T>       the event type
     */
    public <T extends GameEvent> void subscribe(Class<T> eventType, Consumer<T> listener) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
    }

    /**
     * Dispatch an event to all registered listeners for that event's type.
     *
     * @param event the event to publish
     */
    @SuppressWarnings("unchecked")
    public void publish(GameEvent event) {
        List<Consumer<? extends GameEvent>> subscribers = listeners.get(event.getClass());
        if (subscribers != null) {
            for (Consumer<? extends GameEvent> subscriber : subscribers) {
                ((Consumer<GameEvent>) subscriber).accept(event);
            }
        }
    }

    /**
     * Remove a specific listener for the given event type.
     *
     * @param eventType the class of the event
     * @param listener  the consumer to remove
     * @param <T>       the event type
     */
    public <T extends GameEvent> void unsubscribe(Class<T> eventType, Consumer<T> listener) {
        List<Consumer<? extends GameEvent>> subscribers = listeners.get(eventType);
        if (subscribers != null) {
            subscribers.remove(listener);
        }
    }
}
