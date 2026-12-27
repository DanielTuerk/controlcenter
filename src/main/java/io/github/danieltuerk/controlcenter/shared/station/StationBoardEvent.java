package io.github.danieltuerk.controlcenter.shared.station;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.danieltuerk.controlcenter.shared.StateEvent;

import java.time.Duration;
import java.time.Instant;

/**
 * Event for changed data of the station board for a {@link Station}.
 *
 * @author Daniel Tuerk
 */
public sealed interface StationBoardEvent extends StateEvent
        permits StationBoardArrivalEvent, StationBoardDepartureEvent {

    record StationInfo(long stationId,
                       String platform,
                       String train,
                       String timeText,
                       String information) {

        @JsonProperty
        public String key() {
            return "%s:%s:%s".formatted(stationId, platform, train);
        }
    }

    /**
     * @return point in time at which the entry disappears from the board
     */
    Instant expiresAt();

    /**
     * Remaining time to show the entry. Calculated on each serialization, so that a cached event which is sent again
     * does not start over. A duration instead of the point in time is independent of the clock of the client.
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    default long ttlInMs() {
        // event dumps of older versions have no point in time
        if (expiresAt() == null) {
            return 0;
        }
        return Math.max(0, Duration.between(Instant.now(), expiresAt()).toMillis());
    }

}
