package io.github.danieltuerk.controlcenter.service.train;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DrivingLevelRampTest {

    private static final long TRAIN = 1L;
    private static final Duration INTERVAL = Duration.ofMillis(50);
    /**
     * Long enough to never reach the second step in a test.
     */
    private static final Duration LONG_INTERVAL = Duration.ofMinutes(1);

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final DrivingLevelRamp ramp = new DrivingLevelRamp(scheduler);
    private final BlockingQueue<Integer> written = new LinkedBlockingQueue<>();

    @AfterEach
    void shutdown() {
        scheduler.shutdownNow();
    }

    @Test
    void acceleratesFromStandstill() throws InterruptedException {
        ramp.changeLevel(TRAIN, 0, 14, 4, INTERVAL, written::add);

        assertWritten(4, 8, 14);
    }

    @Test
    void brakesStepByStep() throws InterruptedException {
        ramp.changeLevel(TRAIN, 14, 3, 4, INTERVAL, written::add);

        assertWritten(10, 3);
    }

    @Test
    void splitsIntoAsManyStepsOfTheMinimumSizeAsPossible() throws InterruptedException {
        ramp.changeLevel(TRAIN, 2, 6, 2, INTERVAL, written::add);

        assertWritten(4, 6);
    }

    @Test
    void lastStepTakesTheRemainder() throws InterruptedException {
        ramp.changeLevel(TRAIN, 2, 9, 2, INTERVAL, written::add);

        assertWritten(4, 6, 9);
    }

    @Test
    void differenceTooSmallForTwoStepsIsWrittenAtOnce() throws InterruptedException {
        ramp.changeLevel(TRAIN, 2, 5, 2, INTERVAL, written::add);

        assertWritten(5);
    }

    @Test
    void stopIsImmediateAndEndsTheRunningRamp() throws InterruptedException {
        ramp.changeLevel(TRAIN, 0, 14, 4, INTERVAL, written::add);
        ramp.changeLevel(TRAIN, 0, 0, 4, INTERVAL, written::add);

        assertWritten(4, 0);
    }

    @Test
    void newTargetContinuesAtTheLevelOfTheRunningRamp() throws InterruptedException {
        ramp.changeLevel(TRAIN, 0, 20, 4, LONG_INTERVAL, written::add);
        // the known level of the train is outdated
        ramp.changeLevel(TRAIN, 0, 12, 4, INTERVAL, written::add);

        assertWritten(4, 8, 12);
    }

    @Test
    void cancelledRampWritesNoFurtherSteps() throws InterruptedException {
        ramp.changeLevel(TRAIN, 0, 14, 4, INTERVAL, written::add);
        ramp.cancel(TRAIN);

        assertWritten(4);
    }

    @Test
    void stepZeroDisablesTheRamp() throws InterruptedException {
        ramp.changeLevel(TRAIN, 0, 14, 0, INTERVAL, written::add);

        assertWritten(14);
    }

    @Test
    void failureOfFirstStepIsThrownAndStartsNoRamp() {
        assertThrows(IllegalStateException.class, () -> ramp.changeLevel(TRAIN, 0, 14, 4, INTERVAL, level -> {
            throw new IllegalStateException("no device");
        }));

        assertTrue(ramp.activeLevel(TRAIN).isEmpty());
    }

    @Test
    void rampsOfSeveralTrainsAreIndependent() throws InterruptedException {
        final BlockingQueue<Integer> writtenOfOther = new LinkedBlockingQueue<>();
        ramp.changeLevel(TRAIN, 0, 8, 2, INTERVAL, written::add);
        ramp.changeLevel(2L, 14, 6, 4, INTERVAL, writtenOfOther::add);

        assertWritten(2, 4, 6, 8);
        assertEquals(10, writtenOfOther.poll(2, TimeUnit.SECONDS));
        assertEquals(6, writtenOfOther.poll(2, TimeUnit.SECONDS));
    }

    @Test
    void stopOfOneTrainKeepsTheRampOfAnother() throws InterruptedException {
        ramp.changeLevel(2L, 0, 6, 2, INTERVAL, level -> {
        });
        ramp.changeLevel(TRAIN, 0, 6, 2, INTERVAL, written::add);
        ramp.changeLevel(2L, 2, 0, 2, INTERVAL, level -> {
        });

        assertWritten(2, 4, 6);
    }

    /**
     * The bus listener which cancels a ramp holds a lock the write of a step may wait for.
     */
    @Test
    void cancelDoesNotWaitForARunningWrite() throws Exception {
        final var writing = new CountDownLatch(1);
        final var release = new CountDownLatch(1);
        final var writer = CompletableFuture.runAsync(() -> ramp.changeLevel(TRAIN, 0, 14, 2, INTERVAL, level -> {
            writing.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }));
        writing.await(2, TimeUnit.SECONDS);

        CompletableFuture.runAsync(() -> {
            ramp.activeLevel(TRAIN);
            ramp.cancel(TRAIN);
            ramp.cancelAll();
        }).get(1, TimeUnit.SECONDS);

        release.countDown();
        writer.get(2, TimeUnit.SECONDS);
        ramp.cancel(TRAIN);
    }

    private void assertWritten(int... levels) throws InterruptedException {
        for (int level : levels) {
            assertEquals(level, written.poll(2, TimeUnit.SECONDS));
        }
        assertNull(written.poll(INTERVAL.toMillis() * 4, TimeUnit.MILLISECONDS));
    }
}
