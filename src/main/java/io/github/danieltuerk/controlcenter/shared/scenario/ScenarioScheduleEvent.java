package io.github.danieltuerk.controlcenter.shared.scenario;

import io.github.danieltuerk.controlcenter.shared.StateEvent;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.Optional;

/**
 * Event that indicates change to the scheduling of a {@link Scenario}s.
 *
 * @author Daniel Tuerk
 */
@Schema(description = "scenario scheduling state sent via WebSocket")
@Tag(ref = "websocket")
public record ScenarioScheduleEvent(long scenarioId, boolean on, Optional<String> cron) implements StateEvent {

    public static ScenarioScheduleEvent scheduled(long scenarioId, String cron) {
        return new ScenarioScheduleEvent(scenarioId, true, Optional.of(cron));
    }

    public static ScenarioScheduleEvent unscheduled(long scenarioId) {
        return new ScenarioScheduleEvent(scenarioId, false, Optional.empty());
    }

    /**
     * One state per scenario, so clients which connect later still get all scheduled scenarios.
     */
    @Override
    public String getCacheKey() {
        return getClass().getName() + ":" + scenarioId;
    }

}
