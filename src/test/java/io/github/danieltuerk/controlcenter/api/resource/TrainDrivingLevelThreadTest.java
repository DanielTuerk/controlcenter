package io.github.danieltuerk.controlcenter.api.resource;

import io.github.danieltuerk.controlcenter.api.ItUtil;
import io.github.danieltuerk.controlcenter.service.config.ConfigService;
import io.github.danieltuerk.controlcenter.service.train.TrainManager;
import io.github.danieltuerk.controlcenter.service.train.TrainService;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.quarkus.test.junit.QuarkusTest;
import io.vertx.core.Vertx;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class TrainDrivingLevelThreadTest {

    @Inject
    TrainService trainService;

    @Inject
    TrainManager trainManager;

    @Inject
    Vertx vertx;

    @Inject
    ConfigService configService;

    /**
     * Other tests change the config; the interval must be long enough to notice a ramp.
     */
    @BeforeEach
    void enableRamp() {
        configService.saveValue("DRIVING_LEVEL_RAMP_ENABLED", "true");
        configService.saveValue("DRIVING_LEVEL_RAMP_INTERVAL_IN_MILLIS", "1000");
    }

    private int level(Train train) {
        return trainService.trainInstanceByTrain(train).trainStatus().getDrivingLevel();
    }

    private void awaitLevel(Train train, int expected) throws InterruptedException {
        for (int i = 0; i < 100 && level(train) != expected; i++) {
            Thread.sleep(50);
        }
        assertEquals(expected, level(train));
    }

    /**
     * The automatic driving level of a block is set from the thread of the bus feedback, which can be the event loop.
     */
    @Test
    void drivingLevelCanBeChangedOnTheEventLoop() throws Exception {
        ItUtil.setCurrentConstruction(40001);
        ItUtil.connectTestDevice();
        var train = trainManager.load().getFirst();
        // warm the cache of the train, as in production
        trainManager.getById(train.getId());

        var result = new CompletableFuture<Void>();
        vertx.runOnContext(_ -> {
            try {
                trainService.updateDrivingLevelWithRamp(train, 6);
                result.complete(null);
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        result.get(10, TimeUnit.SECONDS);

        // the level is changed asynchronously
        awaitLevel(train, 6);
        trainService.updateDrivingLevel(train.getId(), 0);
        awaitLevel(train, 0);

        // manual control has no ramp, so the level is written at once
        trainService.updateDrivingLevel(train.getId(), 14);
        for (int i = 0; i < 500 && level(train) == 0; i++) {
            Thread.sleep(10);
        }
        assertEquals(14, level(train), "first reported level");
        trainService.updateDrivingLevel(train.getId(), 0);
        awaitLevel(train, 0);
    }

    /**
     * The bus has not confirmed the stop yet, when a block changes the level.
     */
    @Test
    void stopIsNotOverwrittenByAnAutomaticLevel() throws Exception {
        ItUtil.setCurrentConstruction(40001);
        ItUtil.connectTestDevice();
        var train = trainManager.load().getFirst();

        trainService.updateDrivingLevel(train, 10);
        awaitLevel(train, 10);

        trainService.updateDrivingLevel(train, 0);
        trainService.updateAutomaticDrivingLevel(train, 6);

        Thread.sleep(2000);
        assertEquals(0, level(train));
    }
}
