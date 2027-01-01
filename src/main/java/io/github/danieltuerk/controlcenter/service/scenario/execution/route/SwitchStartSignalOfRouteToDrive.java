package io.github.danieltuerk.controlcenter.service.scenario.execution.route;

import io.github.danieltuerk.controlcenter.service.track.TrackProvider;
import io.github.danieltuerk.controlcenter.service.track.TrackViewerService;
import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class SwitchStartSignalOfRouteToDrive {

    private final TrackProvider trackProvider;
    private final SwitchSignalToDrive switchSignalToDrive;
    private final TrackViewerService trackViewerService;

    @Inject
    SwitchStartSignalOfRouteToDrive(TrackProvider trackProvider, SwitchSignalToDrive switchSignalToDrive,
                                    TrackViewerService trackViewerService) {
        this.trackProvider = trackProvider;
        this.switchSignalToDrive = switchSignalToDrive;
        this.trackViewerService = trackViewerService;
    }

    /**
     * Switch the start signal to HP1, or to HP2 (slow) if the signal at the end of the route currently shows red, because
     * the train has to expect to stop there.
     */
    void call(Route route, boolean switchBackToHp0) {
        trackProvider.findStartSignal(route)
                .ifPresent(signal ->
                        switchSignalToDrive.call(signal, driveFunction(route), switchBackToHp0));
    }

    private Signal.FUNCTION driveFunction(Route route) {
        return trackProvider.findEndSignal(route)
                .filter(trackViewerService::isSignalRed)
                .map(_ -> Signal.FUNCTION.HP2)
                .orElse(Signal.FUNCTION.HP1);
    }
}
