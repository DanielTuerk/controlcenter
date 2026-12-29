package io.github.danieltuerk.controlcenter.service.train;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

/**
 * Changes the driving level of trains step by step to the target level, to accelerate and brake smoothly.
 * The difference to the target is split into as many steps as possible, each of at least the minimum step size.
 * The first step is written immediately, each following one after the interval. A new target replaces a running ramp.
 * There is no ramp to level 0, because a stop must be executed at once.
 * <p>
 * Writing is synchronized, but {@link #cancel}, {@link #cancelAll} and {@link #activeLevel} must not wait for it: they
 * are called by the listeners of the bus, which hold the lock of the bus address a running write may wait for.
 */
@Slf4j
class DrivingLevelRamp {

    private final ScheduledExecutorService scheduler;
    private final Map<Long, Ramp> ramps = new ConcurrentHashMap<>();

    DrivingLevelRamp(ScheduledExecutorService scheduler) {
        this.scheduler = scheduler;
    }

    private static final class Ramp {
        private volatile int level;
        private ScheduledFuture<?> task;
    }

    /**
     * Set the driving level of a train.
     *
     * @param trainId      train
     * @param currentLevel last known level of the train, ignored if a ramp is running
     * @param targetLevel  level to reach
     * @param minStep      minimum change of the level per step, 0 or less for no ramp
     * @param interval     time between two steps, zero or less for no ramp
     * @param writer       writes a level to the train. A failure of the first step is thrown to the caller, a failure of
     *                     a later step ends the ramp.
     */
    synchronized void changeLevel(long trainId, int currentLevel, int targetLevel, int minStep, Duration interval,
                                  IntConsumer writer) {
        final int startLevel = activeLevel(trainId).orElse(currentLevel);
        cancel(trainId);

        if (targetLevel == 0 || minStep <= 0 || !interval.isPositive()) {
            writer.accept(targetLevel);
            return;
        }
        final var ramp = new Ramp();
        ramp.level = nextLevel(startLevel, targetLevel, minStep);
        writer.accept(ramp.level);
        if (ramp.level == targetLevel) {
            return;
        }
        ramp.task = scheduler.scheduleWithFixedDelay(() -> nextStep(trainId, ramp, targetLevel, minStep, writer),
                interval.toMillis(), interval.toMillis(), TimeUnit.MILLISECONDS);
        ramps.put(trainId, ramp);
    }

    /**
     * @return the last written level of the running ramp of the train
     */
    OptionalInt activeLevel(long trainId) {
        final var ramp = ramps.get(trainId);
        return ramp == null ? OptionalInt.empty() : OptionalInt.of(ramp.level);
    }

    /**
     * Stop the ramp of the train, it keeps the level of the last step.
     */
    void cancel(long trainId) {
        final var ramp = ramps.remove(trainId);
        if (ramp != null) {
            ramp.task.cancel(false);
        }
    }

    void cancelAll() {
        ramps.values().forEach(ramp -> ramp.task.cancel(false));
        ramps.clear();
    }

    private synchronized void nextStep(long trainId, Ramp ramp, int targetLevel, int minStep, IntConsumer writer) {
        // the ramp was replaced or cancelled while this step was waiting
        if (ramps.get(trainId) != ramp) {
            return;
        }
        ramp.level = nextLevel(ramp.level, targetLevel, minStep);
        try {
            writer.accept(ramp.level);
        } catch (RuntimeException e) {
            log.error("can't change level of train {}, stop the ramp", trainId, e);
            cancel(trainId);
            return;
        }
        if (ramp.level == targetLevel) {
            cancel(trainId);
        }
    }

    private static int nextLevel(int level, int targetLevel, int minStep) {
        // the last step takes the remainder, which would be too small for a step of its own
        if (Math.abs(targetLevel - level) < 2 * minStep) {
            return targetLevel;
        }
        return level < targetLevel ? level + minStep : level - minStep;
    }
}
