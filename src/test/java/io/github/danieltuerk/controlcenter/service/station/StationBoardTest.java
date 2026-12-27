package io.github.danieltuerk.controlcenter.service.station;

import io.github.danieltuerk.controlcenter.service.scenario.statistic.ScenarioStatisticManager;
import io.github.danieltuerk.controlcenter.shared.scenario.Scenario;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardDepartureEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardEvent;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StationBoardTest {

    private static final long TTL = Duration.ofMinutes(2).toMillis();

    private final StationBoardEventFactory.DepartureEventFactory departureFactory =
            new StationBoardEventFactory.DepartureEventFactory();

    @Test
    void cancelledDepartureStaysForTwoMinutesAfterALateFailure() {
        var event = departureFactory.createCancelled(new Scenario(), 1, "1", "train",
                LocalTime.now().minusMinutes(5), "target");

        assertAboutTwoMinutes(event.ttlInMs());
        assertEquals("Train cancelled", event.stationInfo().information());
    }

    @Test
    void cancelledBeforeDepartureStaysUntilTwoMinutesAfterDeparture() {
        var event = departureFactory.createCancelled(new Scenario(), 1, "1", "train",
                LocalTime.now().plusMinutes(5), "target");

        assertTrue(event.ttlInMs() > TTL && event.ttlInMs() <= Duration.ofMinutes(7).toMillis());
    }

    @Test
    void cancelledArrivalStaysForTwoMinutes() {
        var factory = new StationBoardEventFactory.ArrivalEventFactory(Mockito.mock(ScenarioStatisticManager.class));

        var scenario = new Scenario();
        scenario.setId(1L);
        scenario.setCron("0 0 12 * * ?");

        var event = factory.createCancelled(scenario, 1, "1", "train",
                LocalTime.now().minusMinutes(5), "source");

        assertAboutTwoMinutes(event.ttlInMs());
        assertEquals("source", event.sourceStationName());
    }

    @Test
    void sentAgainEventOnlyCarriesTheRemainingTime() {
        var mapper = JsonMapper.builder().build();
        var event = new StationBoardDepartureEvent(new StationBoardEvent.StationInfo(1, "1", "train", "12:00", ""),
                "target", Instant.now().plusSeconds(60));
        var expired = new StationBoardDepartureEvent(event.stationInfo(), "target", Instant.now().minusSeconds(60));

        var json = mapper.readTree(mapper.writeValueAsString(event));

        assertTrue(json.get("ttlInMs").asLong() > 0 && json.get("ttlInMs").asLong() <= 60_000);
        assertEquals(event, mapper.readValue(mapper.writeValueAsString(event), StationBoardDepartureEvent.class));
        assertEquals(0, mapper.readTree(mapper.writeValueAsString(expired)).get("ttlInMs").asLong());
    }

    private static void assertAboutTwoMinutes(long ttlInMs) {
        assertTrue(ttlInMs > TTL - 5_000 && ttlInMs <= TTL, "ttl: " + ttlInMs);
    }

    @Test
    void delayIsCountedInMinutes() {
        assertEquals("", StationBoardService.delayText(Duration.ofSeconds(30)));
        assertEquals("Delayed", StationBoardService.delayText(Duration.ofSeconds(31)));
        assertEquals("Delayed by 2 min", StationBoardService.delayText(Duration.ofSeconds(125)));
    }
}
