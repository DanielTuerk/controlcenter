package io.github.danieltuerk.controlcenter.api.resource;

import io.github.danieltuerk.controlcenter.api.ItUtil;
import io.github.danieltuerk.controlcenter.api.WebSocketEventReceiver;
import io.github.danieltuerk.controlcenter.service.bus.DeviceService;
import io.github.danieltuerk.controlcenter.shared.bus.ProgrammerModeEvent;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.Programmer;
import io.github.danieltuerk.selectrix4java.device.ProgrammerException;
import io.github.danieltuerk.selectrix4java.device.Sx1Programmer;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@QuarkusTest
class TrainProgrammerResourceTest {

    @InjectSpy
    DeviceService deviceService;

    @BeforeEach
    void connect() {
        ItUtil.connectTestDevice();
    }

    @AfterEach
    void disconnect() {
        ItUtil.disconnectTestDevice();
    }

    @Test
    void readSx1() {
        given()
            .when().get("/api/train-programmer/SX1")
            .then()
            .statusCode(200)
            .body("type", equalTo("SX1"))
            .body("address", equalTo(1))
            .body("vmax", equalTo(5))
            .body("afb", equalTo(3))
            .body("pulseWidth", equalTo(2));
    }

    @Test
    void writeSx1() {
        write("""
            {"type":"SX1","address":24,"twoPartStop":true,"vmax":5,"afb":3,"pulseWidth":2}
            """, 200);
    }

    @Test
    void writeSx1WithoutValuesIsRejected() {
        write("""
            {"type":"SX1"}
            """, 400);
    }

    @Test
    void leaveProgrammerMode() {
        var events = new WebSocketEventReceiver();
        given()
                .when().get("/api/train-programmer/SX1")
                .then()
                .statusCode(200);
        events.verifyReceivedEvent(ProgrammerModeEvent.class, "true");
        events.reset();

        leaveMode(200);

        events.verifyReceivedEvent(ProgrammerModeEvent.class, "false");
    }

    @Test
    void leaveWithoutProgrammerMode() {
        leaveMode(200);
    }

    @Test
    void leaveWithoutDevice() {
        doReturn(Optional.empty()).when(deviceService).getConnectedDevice();

        leaveMode(200);
    }

    @Test
    void rejectedLeaveIsReported() throws DeviceAccessException {
        var programmer = mock(Programmer.class);
        doThrow(new ProgrammerException("rejected")).when(programmer).leaveMode();
        connectDevice(programmer);

        leaveMode(502);
    }

    @Test
    void rejectedCommandIsReported() throws DeviceAccessException {
        var sx1 = mock(Sx1Programmer.class);
        when(sx1.read()).thenThrow(new ProgrammerException("rejected"));
        var programmer = mock(Programmer.class);
        when(programmer.sx1()).thenReturn(sx1);
        connectDevice(programmer);

        given()
                .when().get("/api/train-programmer/SX1")
                .then()
                .statusCode(502);
    }

    @Test
    void railVoltageIsNotSwitchedIfProgrammerModeCantBeLeft() throws DeviceAccessException {
        var programmer = mock(Programmer.class);
        doThrow(new ProgrammerException("rejected")).when(programmer).leaveMode();
        var device = connectDevice(programmer);

        given()
                .contentType(ContentType.JSON)
                .when().post("/api/bus/railvoltage")
                .then()
                .statusCode(502);

        verify(device, never()).setRailVoltage(anyBoolean());
    }

    /**
     * Replace the connected device by a mock with the given programmer.
     */
    private Device connectDevice(Programmer programmer) {
        var device = mock(Device.class);
        when(device.programmer()).thenReturn(programmer);
        doReturn(Optional.of(device)).when(deviceService).getConnectedDevice();
        return device;
    }

    private void leaveMode(int expectedStatus) {
        given()
                .when().delete("/api/train-programmer/mode")
                .then()
                .statusCode(expectedStatus);
    }

    private void write(String body, int expectedStatus) {
        given()
            .contentType(ContentType.JSON)
            .body(body)
            .when().put("/api/train-programmer/SX1")
            .then()
            .statusCode(expectedStatus);
    }
}
