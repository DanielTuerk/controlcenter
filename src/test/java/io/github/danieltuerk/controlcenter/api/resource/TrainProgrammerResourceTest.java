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
import io.quarkus.arc.ClientProxy;
import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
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
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@QuarkusTest
class TrainProgrammerResourceTest {

    @Inject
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
    void readFirmwareVersion() {
        // the test device reports the version of the interface documentation's example
        given()
                .when().get("/api/train-programmer/firmware-version")
                .then()
                .statusCode(200)
                .body("major", equalTo(1))
                .body("minor", equalTo(5))
                .body("version", equalTo("1.05"));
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
    void readSx1Extended() {
        // factory settings of the test device: rail connections swapped, AFB without auxiliary channel, soft control
        given()
                .when().get("/api/train-programmer/SX1_EXTENDED")
                .then()
                .statusCode(200)
                .body("type", equalTo("SX1_EXTENDED"))
                .body("swapRailConnection", equalTo(true))
                .body("swapEngineConnection", equalTo(false))
                .body("swapLightConnection", equalTo(false))
                .body("afb", equalTo(true))
                .body("auxChannel", equalTo("NONE"))
                .body("ruleVariant", equalTo(3));
    }

    @Test
    void writeAndReadSx1Extended() {
        writeExtended("""
                {"type":"SX1_EXTENDED","swapRailConnection":false,"swapEngineConnection":true,
                 "swapLightConnection":true,"afb":false,"auxChannel":"AUX_WITH_MAPPING","ruleVariant":4}
                """, 200);

        given()
                .when().get("/api/train-programmer/SX1_EXTENDED")
                .then()
                .statusCode(200)
                .body("swapRailConnection", equalTo(false))
                .body("swapEngineConnection", equalTo(true))
                .body("swapLightConnection", equalTo(true))
                .body("afb", equalTo(false))
                .body("auxChannel", equalTo("AUX_WITH_MAPPING"))
                .body("ruleVariant", equalTo(4));
    }

    @Test
    void invalidSx1ExtendedIsRejected() {
        // without values
        writeExtended("""
                {"type":"SX1_EXTENDED"}
                """, 400);
        // control variant out of range
        writeExtended("""
                {"type":"SX1_EXTENDED","afb":true,"auxChannel":"NONE","ruleVariant":0}
                """, 400);
        // function mapping without auxiliary channel requires AFB
        writeExtended("""
                {"type":"SX1_EXTENDED","afb":false,"auxChannel":"MAPPING_WITHOUT_AUX","ruleVariant":3}
                """, 400);
    }

    @Test
    void writeAndReadSx2Parameter() {
        writeSx2(401, "{\"value\":200}", 200);

        given()
                .when().get("/api/train-programmer/sx2/401")
                .then()
                .statusCode(200)
                .body("parameter", equalTo(401))
                .body("value", equalTo(200));
    }

    @Test
    void invalidSx2WriteIsRejected() {
        writeSx2(11, "{}", 400);
        writeSx2(11, "{\"value\":256}", 400);
        writeSx2(0, "{\"value\":1}", 400);
    }

    @Test
    void readOnlySx2ParameterIsNotWritten() {
        writeSx2(101, "{\"value\":101}", 400);
        writeSx2(106, "{\"value\":1}", 400);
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
        stubConnectedDevice(Optional.empty());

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
        stubConnectedDevice(Optional.of(device));
        return device;
    }

    /**
     * Spy the {@link DeviceService} for the current test only. A spy is a copy of the bean, which the connection
     * listener of the original doesn't know, so no events of the device would be sent for the whole class.
     */
    private void stubConnectedDevice(Optional<Device> device) {
        var spy = spy(ClientProxy.unwrap(deviceService));
        doReturn(device).when(spy).getConnectedDevice();
        QuarkusMock.installMockForInstance(spy, deviceService);
    }

    private void leaveMode(int expectedStatus) {
        given()
                .when().delete("/api/train-programmer/mode")
                .then()
                .statusCode(expectedStatus);
    }

    private void writeSx2(int parameter, String body, int expectedStatus) {
        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().put("/api/train-programmer/sx2/" + parameter)
                .then()
                .statusCode(expectedStatus);
    }

    private void writeExtended(String body, int expectedStatus) {
        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().put("/api/train-programmer/SX1_EXTENDED")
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
