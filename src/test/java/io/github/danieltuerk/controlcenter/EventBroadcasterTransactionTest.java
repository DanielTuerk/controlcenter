package io.github.danieltuerk.controlcenter;

import io.github.danieltuerk.controlcenter.shared.scenario.RoutesChangedEvent;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.websockets.next.WebSocketConnection;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.subscription.UniEmitter;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Events are fired within transactions, but sent by another thread. This thread must not join the transaction,
 * otherwise the commit fails if both threads use it at the same time.
 */
@QuarkusTest
class EventBroadcasterTransactionTest {

    @Inject
    EventBroadcaster eventBroadcaster;

    @Test
    void sendingThreadDoesNotJoinTheTransaction() {
        final var emitter = new AtomicReference<UniEmitter<? super Void>>();
        final var activeInSendingThread = new CompletableFuture<Boolean>();
        final var connection = mock(WebSocketConnection.class);
        when(connection.id()).thenReturn("test-connection");
        when(connection.sendText(anyString())).thenReturn(Uni.createFrom().voidItem());
        eventBroadcaster.onOpen(connection);
        try {
            when(connection.sendText(anyString())).thenAnswer(_ -> Uni.createFrom().<Void>emitter(emitter::set)
                    .onItem().invoke(() -> activeInSendingThread.complete(QuarkusTransaction.isActive())));

            QuarkusTransaction.requiringNew().run(() -> {
                eventBroadcaster.fireEvent(new RoutesChangedEvent(false));
                assertNotNull(emitter.get(), "event not sent");
                Thread.ofPlatform().start(() -> emitter.get().complete(null));

                assertFalse(activeInSendingThread.orTimeout(5, TimeUnit.SECONDS).join());
            });
        } finally {
            eventBroadcaster.onClose(connection);
        }
    }
}
