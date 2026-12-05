package io.github.danieltuerk.controlcenter.service.train;

import io.github.danieltuerk.controlcenter.api.train.programmer.ProgrammerFormat;
import io.github.danieltuerk.controlcenter.service.bus.DeviceService;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.Programmer;
import io.github.danieltuerk.selectrix4java.device.Sx1Decoder;
import io.github.danieltuerk.selectrix4java.device.Sx1Programmer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrainProgrammerServiceTest {

    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    private final Programmer programmer = mock(Programmer.class);
    private TrainProgrammerService service;

    @BeforeEach
    void setUp() throws DeviceAccessException {
        var sx1 = mock(Sx1Programmer.class);
        when(sx1.read()).thenReturn(new Sx1Decoder(1, false, 5, 3, 2));
        when(programmer.sx1()).thenReturn(sx1);
        when(programmer.isModeEnabled()).thenReturn(true);
        var device = mock(Device.class);
        when(device.programmer()).thenReturn(programmer);
        var deviceService = mock(DeviceService.class);
        when(deviceService.getConnectedDevice()).thenReturn(Optional.of(device));
        service = new TrainProgrammerService(deviceService, TIMEOUT);
    }

    @Test
    void modeIsKeptWithinTheIdleTimeout() throws DeviceAccessException {
        service.load(ProgrammerFormat.SX1);

        service.leaveIfIdle(Instant.now().plus(TIMEOUT).minusSeconds(10));

        verify(programmer, never()).leaveMode();
    }

    @Test
    void modeIsLeftAfterTheIdleTimeout() throws DeviceAccessException {
        service.load(ProgrammerFormat.SX1);

        service.leaveIfIdle(Instant.now().plus(TIMEOUT));

        verify(programmer).leaveMode();
    }

    @Test
    void inactiveModeIsNotLeft() throws DeviceAccessException {
        when(programmer.isModeEnabled()).thenReturn(false);

        service.leaveIfIdle(Instant.now().plus(TIMEOUT));

        verify(programmer, never()).leaveMode();
    }
}
