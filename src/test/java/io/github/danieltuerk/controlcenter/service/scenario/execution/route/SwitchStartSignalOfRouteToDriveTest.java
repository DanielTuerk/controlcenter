package io.github.danieltuerk.controlcenter.service.scenario.execution.route;

import io.github.danieltuerk.controlcenter.service.track.TrackProvider;
import io.github.danieltuerk.controlcenter.service.track.TrackViewerService;
import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SwitchStartSignalOfRouteToDriveTest {

    private final TrackProvider trackProvider = mock(TrackProvider.class);
    private final SwitchSignalToDrive switchSignalToDrive = mock(SwitchSignalToDrive.class);
    private final TrackViewerService trackViewerService = mock(TrackViewerService.class);
    private final SwitchStartSignalOfRouteToDrive switchStartSignal =
            new SwitchStartSignalOfRouteToDrive(trackProvider, switchSignalToDrive, trackViewerService);

    private final Route route = new Route();
    private final Signal startSignal = signal(1L);
    private final Signal endSignal = signal(2L);

    @BeforeEach
    void setUp() {
        when(trackProvider.findStartSignal(route)).thenReturn(Optional.of(startSignal));
        when(trackProvider.findEndSignal(route)).thenReturn(Optional.of(endSignal));
    }

    @Test
    void hp2IfNextSignalIsRed() {
        when(trackViewerService.isSignalRed(endSignal)).thenReturn(true);

        switchStartSignal.call(route, true);

        verify(switchSignalToDrive).call(startSignal, Signal.FUNCTION.HP2, true);
    }

    @Test
    void hp1IfNextSignalIsNotRed() {
        switchStartSignal.call(route, true);

        verify(switchSignalToDrive).call(startSignal, Signal.FUNCTION.HP1, true);
    }

    @Test
    void hp1WithoutNextSignal() {
        when(trackProvider.findEndSignal(route)).thenReturn(Optional.empty());

        switchStartSignal.call(route, false);

        verify(switchSignalToDrive).call(startSignal, Signal.FUNCTION.HP1, false);
    }

    private static Signal signal(long id) {
        var signal = new Signal();
        signal.setId(id);
        return signal;
    }
}
