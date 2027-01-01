package io.github.danieltuerk.controlcenter.service.track;

import io.github.danieltuerk.controlcenter.service.scenario.ScenarioDataProvider;
import io.github.danieltuerk.controlcenter.service.scenario.route.RouteDataProvider;
import io.github.danieltuerk.controlcenter.service.track.block.TrackBlockDataProvider;
import io.github.danieltuerk.controlcenter.shared.constrution.CurrentConstructionChangeEvent;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackBlockDataChangedEvent;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackChangedEvent;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackPartDataChangedEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

/**
 * Apply changes of the editor to the running application, so that no restart is needed. Track, routes and scenarios
 * contain copies of the track blocks, therefore all of them are loaded again after each change of the track.
 * <p>
 * The events are observed after the commit of the change, so that the old data can't be cached again. A new
 * transaction is needed to read from the database at this point.
 */
@Slf4j
@ApplicationScoped
public class TrackLayoutReloader {

    private final TrackBlockDataProvider trackBlockDataProvider;
    private final TrackDataProvider trackDataProvider;
    private final RouteDataProvider routeDataProvider;
    private final ScenarioDataProvider scenarioDataProvider;
    private final TrackRegistration trackRegistration;

    public TrackLayoutReloader(TrackBlockDataProvider trackBlockDataProvider, TrackDataProvider trackDataProvider,
                               RouteDataProvider routeDataProvider, ScenarioDataProvider scenarioDataProvider,
                               TrackRegistration trackRegistration) {
        this.trackBlockDataProvider = trackBlockDataProvider;
        this.trackDataProvider = trackDataProvider;
        this.routeDataProvider = routeDataProvider;
        this.scenarioDataProvider = scenarioDataProvider;
        this.trackRegistration = trackRegistration;
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    void onConstructionChanged(
            @Observes(during = TransactionPhase.AFTER_SUCCESS) CurrentConstructionChangeEvent event) {
        reload();
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    void onTrackChanged(@Observes(during = TransactionPhase.AFTER_SUCCESS) TrackChangedEvent event) {
        reload();
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    void onTrackPartChanged(@Observes(during = TransactionPhase.AFTER_SUCCESS) TrackPartDataChangedEvent event) {
        reload();
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    void onTrackBlockChanged(@Observes(during = TransactionPhase.AFTER_SUCCESS) TrackBlockDataChangedEvent event) {
        reload();
    }

    private synchronized void reload() {
        log.debug("reload track layout");
        // the order matters: each step reads the data of the previous ones
        trackBlockDataProvider.invalidateCache();
        trackDataProvider.invalidateCache();
        trackRegistration.reregisterTrack();
        routeDataProvider.reload();
        scenarioDataProvider.reload();
    }
}
