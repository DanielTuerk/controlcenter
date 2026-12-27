package io.github.danieltuerk.controlcenter.shared;

import io.github.danieltuerk.controlcenter.shared.scenario.ScenarioScheduleEvent;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScenarioScheduleEventTest {

    @Test
    void cachesTheLatestScheduleStatePerScenario() {
        var cache = new EventCache();
        cache.addEvent(ScenarioScheduleEvent.scheduled(1, "0 0 * * * ?"));
        cache.addEvent(ScenarioScheduleEvent.scheduled(2, "0 0 * * * ?"));
        cache.addEvent(ScenarioScheduleEvent.unscheduled(1));

        var events = cache.getCachedEvents().get(ScenarioScheduleEvent.class.getName());

        assertEquals(2, events.size());
        assertEquals(ScenarioScheduleEvent.unscheduled(1),
                events.get(ScenarioScheduleEvent.unscheduled(1).getCacheKey()));
    }

    /**
     * The frontend keeps one state per "cacheKey" of the JSON.
     */
    @Test
    void serializesTheCacheKey() {
        var event = ScenarioScheduleEvent.scheduled(1, "0 0 * * * ?");

        var json = JsonMapper.builder().build().writeValueAsString(event);

        assertTrue(json.contains("\"cacheKey\":\"" + event.getCacheKey() + "\""), json);
    }
}
