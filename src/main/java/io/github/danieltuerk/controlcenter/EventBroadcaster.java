package io.github.danieltuerk.controlcenter;

import io.github.danieltuerk.controlcenter.shared.Event;
import io.github.danieltuerk.controlcenter.shared.EventCache;
import io.github.danieltuerk.controlcenter.shared.StateEvent;
import io.github.danieltuerk.controlcenter.shared.bus.BusDataEvent;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.websockets.next.Connection;
import io.quarkus.websockets.next.OnBinaryMessage;
import io.quarkus.websockets.next.OnClose;
import io.quarkus.websockets.next.OnOpen;
import io.quarkus.websockets.next.WebSocket;
import io.quarkus.websockets.next.WebSocketConnection;
import io.smallrye.context.api.CurrentThreadContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.context.ThreadContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

/**
 * Broadcaster for the events send over websocket.
 *
 * @author Daniel Tuerk
 */
@Slf4j
@WebSocket(path = "/websocket")
@ApplicationScoped
public class EventBroadcaster {

    private final EventCache eventCache;
    private final Set<WebSocketConnection> connections = new CopyOnWriteArraySet<>();
    private final JsonMapper jsonMapper;
    private final MeterRegistry meterRegistry;

    @Inject
    public EventBroadcaster(JsonMapper jsonMapper, EventCache eventCache, MeterRegistry meterRegistry) {
        this.jsonMapper = jsonMapper;
        this.eventCache = eventCache;
        this.meterRegistry = meterRegistry;
    }

    /**
     * Synchronized with {@link #fireEvent(Event)}, otherwise a cached event could be sent after a newer one.
     */
    @OnOpen
    public synchronized void onOpen(WebSocketConnection connection) {
        connections.add(connection);
        log.debug("Client connected: {}", connection.id());
        meterRegistry.counter(MetricConstants.WEBSOCKET_CONNECTIONS_OPENED_TOTAL).increment();

        connection.sendText("clientId: %s".formatted(connection.id()))
            .subscribe().with(
                ignored -> {
                },
                failure -> log.error("failed to sent clientId to {}", connection.id(), failure)
            );

        // send all missed messages while not connected
        eventCache.getEvents().forEach(cachedEvent ->
            cachedEvent.values()
                .forEach(event -> sendEvent(event, Set.of(connection)))
        );
    }

    @OnClose
    public void onClose(WebSocketConnection connection) {
        connections.remove(connection);
        log.debug("Client disconnected: {}", connection.id());
        meterRegistry.counter(MetricConstants.WEBSOCKET_CONNECTIONS_CLOSED_TOTAL).increment();
    }

    @OnBinaryMessage
    public void onBinaryMessage(WebSocketConnection ignored1, byte[] ignored2) {
    }

    /**
     * Fire the given event to client.
     * <p>
     * Events are often fired within a transaction. It must not be propagated to the thread which sends the event,
     * otherwise the commit can fail because of two threads using the same transaction.
     *
     * @param event {@link Event}
     */
    @CurrentThreadContext(unchanged = ThreadContext.TRANSACTION)
    public synchronized void fireEvent(Event event) {
        sendEvent(event);
        saveLastSendEvent(event);
    }

    @CurrentThreadContext(unchanged = ThreadContext.TRANSACTION)
    public synchronized void fireTrackingEvent(Event event, Set<String> connectionIds) {
        sendEvent(event, connections.stream()
            .filter(webSocketConnection -> connectionIds.contains(webSocketConnection.id()))
            .collect(Collectors.toSet()));
    }

    private void sendEvent(Event event) {
        sendEvent(event, connections);
    }

    private void sendEvent(Event event, Set<WebSocketConnection> connections) {
        meterRegistry.counter(MetricConstants.EVENTS_BROADCAST_TOTAL, "type", event.getClass().getSimpleName())
                .increment();

        if (event.getClass() != BusDataEvent.class) {
            // avoid log spam
            log.debug("sending {} to {}", event, connections.stream().map(Connection::id).collect(Collectors.toSet()));
        }

        String json;
        try {
            json = jsonMapper.writeValueAsString(event);
            connections.forEach(connection -> {
                try {
                    connection.sendText(
                            "%s: %s".formatted(event.getClass().getSimpleName(), json))
                        .subscribe().with(
                            ignored -> {
                            },
                            failure -> log.error("failed to sent event to {}", connection.id(), failure)
                        );
                } catch (Exception e) {
                    log.debug("Failed to send event to {}", connection.id(), e);
                }
            });
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize DTO", e);
        }
    }

    private synchronized void saveLastSendEvent(Event event) {
        if (event instanceof StateEvent) {
            eventCache.addEvent((StateEvent) event);
        }
    }

}