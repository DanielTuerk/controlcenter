package io.github.danieltuerk.controlcenter.service.track;

import io.github.danieltuerk.controlcenter.shared.bus.BusAddressBit;
import io.github.danieltuerk.controlcenter.shared.track.model.BusDataConfiguration;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import org.junit.jupiter.api.Test;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SignalStateServiceTest {

    private static final int RED1 = 1;
    private static final int GREEN1 = 2;
    private static final int YELLOW1 = 3;
    private static final int GREEN2 = 4;
    private static final int YELLOW2 = 5;

    private final SignalStateService service = new SignalStateService();

    @Test
    void hp2ShowsGreenAndYellow() {
        assertEquals(Set.of(GREEN1, YELLOW1), lightsOn(signal(Signal.SIGNAL_TYPE.EXIT), Signal.FUNCTION.HP2));
        assertEquals(Set.of(GREEN1, YELLOW1), lightsOn(signal(Signal.SIGNAL_TYPE.ENTER), Signal.FUNCTION.HP2));
        assertEquals(Set.of(GREEN1, YELLOW2), lightsOn(signal(Signal.SIGNAL_TYPE.BEFORE), Signal.FUNCTION.HP2));
    }

    @Test
    void hp2FallsBackToHp1WithoutYellow() {
        assertEquals(Set.of(GREEN1), lightsOn(signal(Signal.SIGNAL_TYPE.BLOCK), Signal.FUNCTION.HP2));

        var exit = signal(Signal.SIGNAL_TYPE.EXIT);
        exit.setSignalConfigYellow1(null);
        assertEquals(Set.of(GREEN1), lightsOn(exit, Signal.FUNCTION.HP2));

        var before = signal(Signal.SIGNAL_TYPE.BEFORE);
        before.setSignalConfigYellow2(null);
        assertEquals(Set.of(GREEN1, GREEN2), lightsOn(before, Signal.FUNCTION.HP2));
    }

    private Set<Integer> lightsOn(Signal signal, Signal.FUNCTION function) {
        return service.convertToLights(signal, function).stream()
                .filter(Objects::nonNull)
                .filter(BusAddressBit::bitState)
                .map(BusAddressBit::bit)
                .collect(Collectors.toSet());
    }

    private static Signal signal(Signal.SIGNAL_TYPE type) {
        var signal = new Signal();
        signal.setType(type);
        signal.setSignalConfigRed1(config(RED1));
        signal.setSignalConfigGreen1(config(GREEN1));
        signal.setSignalConfigYellow1(config(YELLOW1));
        signal.setSignalConfigGreen2(config(GREEN2));
        signal.setSignalConfigYellow2(config(YELLOW2));
        return signal;
    }

    private static BusDataConfiguration config(int bit) {
        return new BusDataConfiguration(1, 50, bit, true);
    }
}
