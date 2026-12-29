package io.github.danieltuerk.controlcenter.service.scenario.execution.route;

import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.scenario.Scenario;
import io.github.danieltuerk.selectrix4java.block.BlockListener;
import io.github.danieltuerk.selectrix4java.block.FeedbackBlockListener;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.subscription.Cancellable;

import java.time.Duration;

/**
 * Implementation of {@link FeedbackBlockListener} for the end block of the {@link Route}.
 * If the train enters the end block, the listener will call the {@link #trainEnterRouteEnd()}.
 * There could be any train to trigger the occupied state but the block is reserved for the train of the
 * {@link Scenario} and there should be no other one during the
 * execution.
 * The {@link FeedbackBlockListener} isn't used because the information is received too late by the delay to stop the
 * train in the end block.
 * The block must stay occupied for the debounce time: a train entering the block can cause a short occupied signal
 * before its next axle reaches the block. Stopping on that signal would leave a slow train in front of a block which is
 * reported as free again.
 * 
 * @author Daniel Tuerk
 */
abstract class RouteEndBlockListener implements BlockListener {

    private final Route route;

    private final Duration debounce;
    private Cancellable pendingEnter;

    /**
     * @param route    route with the end block
     * @param debounce time the block must stay occupied, zero to react immediately
     */
    RouteEndBlockListener(Route route, Duration debounce) {
        this.route = route;
        this.debounce = debounce;
    }

    @Override
    public void blockOccupied(int blockNr) {
        // don't wait for the feedback address of the train, it is too slow
        if (!isEndBlock(blockNr)) {
            return;
        }
        if (debounce.isZero()) {
            trainEnterRouteEnd();
            return;
        }
        synchronized (this) {
            if (pendingEnter == null) {
                pendingEnter = Uni.createFrom().voidItem()
                        .onItem().delayIt().by(debounce)
                        .subscribe().with(unused -> trainEnterRouteEnd());
            }
        }
    }

    @Override
    public void blockFreed(int blockNr) {
        if (isEndBlock(blockNr)) {
            cancel();
        }
    }

    /**
     * Discard an occupied state which is still in the debounce time.
     */
    synchronized void cancel() {
        if (pendingEnter != null) {
            pendingEnter.cancel();
            pendingEnter = null;
        }
    }

    private boolean isEndBlock(int blockNr) {
        return blockNr == route.getEnd().getBlockFunction().getBit();
    }

    /**
     * The train reached the end block of the route.
     */
    protected abstract void trainEnterRouteEnd();

}
