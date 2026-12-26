package io.github.danieltuerk.controlcenter.shared;

import io.github.danieltuerk.controlcenter.shared.device.DeviceConnectionEvent;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.Getter;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache for {@link StateEvent}s. Each event will be cached by the class name and the {@link StateEvent#getCacheKey()}.
 *
 * @author Daniel Tuerk
 */
@Getter
@ApplicationScoped
public class EventCache {

    /**
     * Cached events by event class name. Entries contains the events by the cache key.
     */
    private final Map<String, Map<String, StateEvent>> cachedEvents = new ConcurrentHashMap<>();

    /**
     * Add the given event to the cache. Already existing event will be overridden.
     *
     * @apiNote synchronized to guarantee the insert order for later playback
     * @param event {@link E} to cache
     * @param <E> {@link Event} which also implements {@link StateEvent}
     */
    public synchronized <E extends StateEvent> void addEvent(final E event) {
        String key = event.getClass().getName();
        if (!cachedEvents.containsKey(key)) {
            // guarantee the insert order
            cachedEvents.put(key, new LinkedHashMap<>());
        }
        String cacheKey = event.getCacheKey();
        // remove first to move an updated event to the end, the playback has to be in the order of the last changes
        cachedEvents.get(key).remove(cacheKey);
        cachedEvents.get(key).put(cacheKey, event);
    }

    /**
     * @return snapshot of the cached events, safe to iterate while new events are added
     */
    public synchronized Collection<Map<String, StateEvent>> getEvents() {
        return cachedEvents.values().stream()
                .<Map<String, StateEvent>>map(LinkedHashMap::new)
                .toList();
    }

    /**
     * Clear the cached events.
     */
    public void clear() {
        cachedEvents.keySet()
            .stream()
            .filter(eventClazzName -> !eventClazzName.equals(DeviceConnectionEvent.class.getName()))
            .forEach(cachedEvents::remove);
    }
}
