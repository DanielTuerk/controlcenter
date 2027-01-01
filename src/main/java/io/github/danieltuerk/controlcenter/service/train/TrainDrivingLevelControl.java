package io.github.danieltuerk.controlcenter.service.train;

import io.github.danieltuerk.controlcenter.service.config.ConfigService;
import io.github.danieltuerk.controlcenter.shared.config.ConfigNotAvailableException;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.DeviceManager;
import io.quarkus.runtime.BlockingOperationControl;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

/**
 * Writes the driving level of the trains to the device, at once or step by step by the {@link DrivingLevelRamp}.
 * It guarantees that a stop is never overwritten by an older or automatic change of the level.
 */
@Slf4j
@ApplicationScoped
class TrainDrivingLevelControl {

    private static final int MAX_LEVEL = 31;

    private final DeviceManager deviceManager;
    private final ConfigService configService;

    private final ScheduledExecutorService rampScheduler =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("driving-level-ramp").daemon().factory());
    /**
     * Also the lock for all changes of the level.
     */
    private final DrivingLevelRamp ramp = new DrivingLevelRamp(rampScheduler);

    /**
     * Number of the latest request of each train.
     */
    private final Map<Long, Long> requests = new ConcurrentHashMap<>();
    /**
     * Last level of each train, either sent or reported by the bus, whichever is newer.
     */
    private final Map<Long, Integer> currentLevels = new ConcurrentHashMap<>();
    /**
     * Level of each train set by manual control, by an automatic start or by an external control. It's the reference
     * (100 %) for the changes of {@link #changeLevelOfDrivingTrain}.
     */
    private final Map<Long, Integer> baseLevels = new ConcurrentHashMap<>();
    /**
     * To distinguish the reports of own levels from external changes.
     */
    private final Map<Long, SentLevels> sentLevels = new ConcurrentHashMap<>();
    /**
     * Trains with a sent stop, for which the bus has not reported any level since.
     */
    private final Set<Long> unconfirmedStops = ConcurrentHashMap.newKeySet();

    @Inject
    TrainDrivingLevelControl(DeviceManager deviceManager, ConfigService configService) {
        this.deviceManager = deviceManager;
        this.configService = configService;
    }

    /**
     * Change the level at once. A running ramp is ended.
     */
    void changeLevel(Train train, int level) {
        validate(level);
        synchronized (ramp) {
            rememberBaseLevel(train.getId(), level);
            writeAtOnce(train, level);
        }
    }

    /**
     * Change the level step by step, except for level 0, which stops the train immediately.
     * <p>
     * The ramp needs the config from the database. On a thread which must not block (the bus feedback can arrive on
     * the event loop) the change is therefore executed by the ramp thread.
     */
    void changeLevelWithRamp(Train train, int level) {
        if (level == 0) {
            changeLevel(train, level);
            return;
        }
        validate(level);
        rememberBaseLevel(train.getId(), level);
        startRamp(train, level, nextRequest(train));
    }

    /**
     * Same as {@link #changeLevelWithRamp}, but only for a driving train. A standing train is not started, also not if
     * the bus has not confirmed its stop yet.
     *
     * @param percent new level in percent of the base level of the train, the train is never stopped by it
     */
    void changeLevelOfDrivingTrain(Train train, int percent) {
        final int level;
        final long request;
        // no stop can happen between the check and taking the number of this request
        synchronized (ramp) {
            if (!isDriving(train)) {
                return;
            }
            final int baseLevel = baseLevels.getOrDefault(train.getId(), currentLevel(train));
            level = Math.clamp(Math.round(baseLevel * percent / 100.0), 1, MAX_LEVEL);
            request = nextRequest(train);
        }
        startRamp(train, level, request);
    }

    /**
     * Must be called for each level reported by the bus. Must not wait for the lock of the ramp, see
     * {@link DrivingLevelRamp}.
     */
    void levelReported(long trainId, int level) {
        if (!sentLevels(trainId).reported(level)) {
            rememberBaseLevel(trainId, level);
        }
        // the late confirmation of an own stop must not affect a train which was started again meanwhile
        if (unconfirmedStops.remove(trainId) && level == 0) {
            return;
        }
        currentLevels.put(trainId, level);
        // a ramp never writes 0, so the train was stopped from outside, e.g. by a hand controller
        if (level == 0) {
            ramp.cancel(trainId);
        }
    }

    /**
     * End all ramps and forget the levels, to be called when the device is disconnected.
     */
    void reset() {
        ramp.cancelAll();
        currentLevels.clear();
        baseLevels.clear();
        sentLevels.clear();
        unconfirmedStops.clear();
    }

    @PreDestroy
    void shutdown() {
        rampScheduler.shutdownNow();
    }

    private static void validate(int level) {
        if (level < 0 || level > MAX_LEVEL) {
            throw new RuntimeException("invalid level " + level + " (0-31)");
        }
    }

    /**
     * A stop keeps the base level, because it's no speed to which a block could refer.
     */
    private void rememberBaseLevel(long trainId, int level) {
        if (level > 0) {
            baseLevels.put(trainId, level);
        }
    }

    private SentLevels sentLevels(long trainId) {
        return sentLevels.computeIfAbsent(trainId, _ -> new SentLevels());
    }

    /**
     * Levels sent to a train which the bus has not reported yet, in the order of sending.
     */
    private static final class SentLevels {
        private final List<Integer> unreported = new ArrayList<>();
        private int lastReported = 0;

        synchronized void sent(int level) {
            // the train module doesn't send the last reported level again, so there will be no report
            if (level != lastReported) {
                unreported.add(level);
            }
        }

        /**
         * @return {@code true} if it's the report of a sent level, {@code false} for an external change
         */
        synchronized boolean reported(int level) {
            lastReported = level;
            final int index = unreported.indexOf(level);
            // the bus only reports the latest level, so skipped older ones won't be reported anymore
            unreported.subList(0, index + 1).clear();
            return index >= 0;
        }
    }

    private boolean isDriving(Train train) {
        return ramp.activeLevel(train.getId()).isPresent() || currentLevel(train) > 0;
    }

    private int currentLevel(Train train) {
        return currentLevels.getOrDefault(train.getId(), 0);
    }

    private long nextRequest(Train train) {
        return requests.merge(train.getId(), 1L, Long::sum);
    }

    /**
     * Must be called while holding the lock of the ramp, so no other request can get in between.
     */
    private void writeAtOnce(Train train, int level) {
        nextRequest(train);
        ramp.changeLevel(train.getId(), currentLevel(train), level, 0, Duration.ZERO,
                nextLevel -> write(train, nextLevel));
    }

    private void startRamp(Train train, int level, long request) {
        if (BlockingOperationControl.isBlockingAllowed()) {
            startRampNow(train, level, request);
            return;
        }
        rampScheduler.execute(() -> {
            try {
                startRampNow(train, level, request);
            } catch (RuntimeException e) {
                log.error("can't change level of train {}", train, e);
            }
        });
    }

    private void startRampNow(Train train, int level, long request) {
        final var config = loadRampConfig();
        synchronized (ramp) {
            // a newer request, e.g. a stop, must not be overwritten
            if (requests.get(train.getId()) == request) {
                ramp.changeLevel(train.getId(), currentLevel(train), level, config.minStep(), config.interval(),
                        nextLevel -> write(train, nextLevel));
            }
        }
    }

    private record RampConfig(int minStep, Duration interval) {
        private static final RampConfig NO_RAMP = new RampConfig(0, Duration.ZERO);
    }

    private RampConfig loadRampConfig() {
        try {
            return configService.isDrivingLevelRampEnabled()
                    ? new RampConfig(configService.getDrivingLevelRampStep(),
                    Duration.ofMillis(configService.getDrivingLevelRampIntervalInMillis()))
                    : RampConfig.NO_RAMP;
        } catch (NumberFormatException | ConfigNotAvailableException e) {
            // the train must still brake, so change the level at once
            log.error("invalid config of the driving level ramp, change the level without ramp", e);
            return RampConfig.NO_RAMP;
        }
    }

    private void write(Train train, int level) {
        try {
            final var trainModule = deviceManager.getConnectedDevice()
                    .orElseThrow(() -> new RuntimeException("no connected device"))
                    .getTrainModule((byte) train.getAddress().intValue());
            // before sending, because the bus can report the level at any time afterwards
            currentLevels.put(train.getId(), level);
            sentLevels(train.getId()).sent(level);
            if (level == 0) {
                unconfirmedStops.add(train.getId());
            }
            trainModule.setDrivingLevel(level);
        } catch (DeviceAccessException e) {
            String msg = "can't change level of train " + train;
            log.error(msg, e);
            throw new RuntimeException(msg);
        }
    }
}
