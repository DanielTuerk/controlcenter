package io.github.danieltuerk.controlcenter.service.scenario;

import io.github.danieltuerk.controlcenter.api.ItUtil;
import io.github.danieltuerk.controlcenter.service.scenario.execution.ScenarioExecutor;
import io.github.danieltuerk.controlcenter.shared.scenario.Scenario;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/**
 * A scheduled scenario must start with the data of the last change, also if the cache has to be loaded by the job.
 */
@QuarkusTest
class ScenarioScheduleReloadTest {

    @InjectMock
    ScenarioExecutor scenarioExecutor;
    @Inject
    ScenarioService scenarioService;
    @Inject
    ScenarioManager scenarioManager;

    @Test
    void scheduledScenarioStartsWithChangedData() throws InterruptedException {
        // no verify with timeout: it would hold the lock of the synchronized method and block the job
        final var startedScenarios = new LinkedBlockingQueue<Scenario>();
        doAnswer(invocation -> startedScenarios.add(invocation.getArgument(0)))
                .when(scenarioExecutor).startScenario(any());

        ItUtil.setCurrentConstruction(40001);
        final var scenario = scenarioManager.getScenarios().getFirst();
        final var originalName = scenario.getName();
        final var originalCron = scenario.getCron();
        scenario.setCron("* * * * * ?");
        scenarioService.schedule(scenario);
        try {
            // a different object than the scheduled one, the update invalidates the cache
            final var changed = copyOf(scenario);
            changed.setName("changed after schedule");
            scenarioManager.updateScenario(scenario.getId(), changed);

            // the first run can still be before the change
            Scenario started;
            do {
                started = startedScenarios.poll(5, TimeUnit.SECONDS);
                assertNotNull(started, "scenario not started with the changed data");
            } while (!"changed after schedule".equals(started.getName()));
            assertTrue(started.getRouteSequences().stream().allMatch(x -> x.getRoute().hasTrack()));
        } finally {
            scenarioService.unschedule(scenario.getId());
            scenario.setName(originalName);
            scenario.setCron(originalCron);
            scenarioManager.updateScenario(scenario.getId(), scenario);
        }
    }

    private static Scenario copyOf(Scenario scenario) {
        final var copy = new Scenario();
        copy.setId(scenario.getId());
        copy.setCron(scenario.getCron());
        copy.setTrain(scenario.getTrain());
        copy.setTrainDrivingDirection(scenario.getTrainDrivingDirection());
        copy.setStartDrivingLevel(scenario.getStartDrivingLevel());
        copy.setRouteSequences(scenario.getRouteSequences());
        return copy;
    }
}
