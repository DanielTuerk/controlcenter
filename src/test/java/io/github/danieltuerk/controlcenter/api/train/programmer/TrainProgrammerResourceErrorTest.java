package io.github.danieltuerk.controlcenter.api.train.programmer;

import io.github.danieltuerk.controlcenter.service.bus.DeviceService;
import io.github.danieltuerk.controlcenter.service.train.TrainProgrammerService;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.Programmer;
import io.github.danieltuerk.selectrix4java.device.ProgrammerException;
import io.github.danieltuerk.selectrix4java.device.Sx1Programmer;
import jakarta.ws.rs.WebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Errors of the central unit are reported as bad gateway. Runs without Quarkus: replacing the device of the running
 * application by a mock isn't reliable, the real test device would answer instead.
 */
class TrainProgrammerResourceErrorTest {

    private final Programmer programmer = mock(Programmer.class);
    private TrainProgrammerResource resource;

    @BeforeEach
    void setUp() {
        var device = mock(Device.class);
        when(device.programmer()).thenReturn(programmer);
        var deviceService = mock(DeviceService.class);
        when(deviceService.getConnectedDevice()).thenReturn(Optional.of(device));
        resource = new TrainProgrammerResource(new TrainProgrammerService(deviceService, Duration.ofMinutes(5)));
    }

    @Test
    void rejectedLeaveIsReported() throws DeviceAccessException {
        doThrow(new ProgrammerException("rejected")).when(programmer).leaveMode();

        assertBadGateway(resource::leaveMode);
    }

    @Test
    void rejectedCommandIsReported() throws DeviceAccessException {
        var sx1 = mock(Sx1Programmer.class);
        when(sx1.read()).thenThrow(new ProgrammerException("rejected"));
        when(programmer.sx1()).thenReturn(sx1);

        assertBadGateway(() -> resource.getById(ProgrammerFormat.SX1));
    }

    private void assertBadGateway(Executable request) {
        var error = assertThrows(WebApplicationException.class, request);
        assertEquals(502, error.getResponse().getStatus());
    }
}
