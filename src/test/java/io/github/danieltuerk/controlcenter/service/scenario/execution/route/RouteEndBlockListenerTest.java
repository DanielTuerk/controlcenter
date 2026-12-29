package io.github.danieltuerk.controlcenter.service.scenario.execution.route;

import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.track.model.BusDataConfiguration;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackBlock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteEndBlockListenerTest {

    private static final int END_BIT = 3;
    private static final Duration DEBOUNCE = Duration.ofMillis(200);

    private final Semaphore entered = new Semaphore(0);

    @Test
    void shortOccupiedSignalDoesNotEnterRouteEnd() throws InterruptedException {
        var listener = createListener(DEBOUNCE);

        listener.blockOccupied(END_BIT);
        listener.blockFreed(END_BIT);

        assertFalse(waitForEnter());
    }

    @Test
    void stayingOccupiedEntersRouteEndOnce() throws InterruptedException {
        var listener = createListener(DEBOUNCE);

        listener.blockOccupied(END_BIT);
        listener.blockFreed(END_BIT);
        listener.blockOccupied(END_BIT);

        assertTrue(waitForEnter());
        assertFalse(waitForEnter());
    }

    @Test
    void otherBlocksAreIgnored() throws InterruptedException {
        var listener = createListener(DEBOUNCE);

        listener.blockOccupied(END_BIT + 1);
        assertFalse(waitForEnter());

        listener.blockOccupied(END_BIT);
        listener.blockFreed(END_BIT + 1);
        assertTrue(waitForEnter());
    }

    @Test
    void cancelDiscardsPendingSignal() throws InterruptedException {
        var listener = createListener(DEBOUNCE);

        listener.blockOccupied(END_BIT);
        listener.cancel();

        assertFalse(waitForEnter());
    }

    @Test
    void withoutDebounceRouteEndIsEnteredImmediately() {
        createListener(Duration.ZERO).blockOccupied(END_BIT);

        assertTrue(entered.tryAcquire());
    }

    private boolean waitForEnter() throws InterruptedException {
        return entered.tryAcquire(DEBOUNCE.toMillis() * 4, TimeUnit.MILLISECONDS);
    }

    private RouteEndBlockListener createListener(Duration debounce) {
        var endBlock = new TrackBlock();
        endBlock.setBlockFunction(new BusDataConfiguration(1, 70, END_BIT, true));
        var route = new Route();
        route.setEnd(endBlock);

        return new RouteEndBlockListener(route, debounce) {
            @Override
            protected void trainEnterRouteEnd() {
                entered.release();
            }
        };
    }
}
