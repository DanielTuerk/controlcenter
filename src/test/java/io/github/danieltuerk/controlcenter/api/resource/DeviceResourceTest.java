package io.github.danieltuerk.controlcenter.api.resource;

import io.github.danieltuerk.controlcenter.api.BaseIt;
import io.github.danieltuerk.controlcenter.api.ItUtil;
import io.github.danieltuerk.controlcenter.shared.bus.RailVoltageEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceConnectionEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceDataChangedEvent;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DeviceResourceTest extends BaseIt {

    @Test
    @Order(1)
    void testListAllDevices() {
        given()
            .when().get("/api/devices")
            .then()
            .statusCode(200)
            .body("$", hasSize(greaterThanOrEqualTo(1)))
            .body("[0].key", notNullValue())
            .body("[0].type", notNullValue());
    }

    @Test
    @Order(2)
    void testGetAvailableDevices() {
        given()
            .when().get("/api/devices/available")
            .then()
            .statusCode(200)
            .body("$", notNullValue());
    }

    @Test
    @Order(3)
    void testGetDeviceById_Found() {
        Long deviceId = given()
            .when().get("/api/devices")
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getLong("[0].id");

        given()
            .pathParam("id", deviceId)
            .when().get("/api/devices/{id}")
            .then()
            .statusCode(200)
            .body("id", equalTo(deviceId.intValue()))
            .body("key", notNullValue())
            .body("type", notNullValue());
    }

    @Test
    @Order(4)
    void testGetDeviceById_NotFound() {
        given()
            .pathParam("id", 999L)
            .when().get("/api/devices/{id}")
            .then()
            .statusCode(404);
    }

    @Test
    @Order(5)
    void testCreateDevice() {
        int initialCount = given()
            .when().get("/api/devices")
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("$")
            .size();

        var createdId = given()
            .contentType(ContentType.JSON)
            .body("{\"key\":\"IT-DEVICE-1\",\"type\":\"TEST\"}")
            .when()
            .post("/api/devices")
            .then()
            .statusCode(201)
            .body("key", equalTo("IT-DEVICE-1"))
            .extract()
            .jsonPath()
            .getLong("id");

        // Verify WebSocket event was received
        EVENT_RECEIVER.verifyReceivedEvent(DeviceDataChangedEvent.class, "\"itemId\":" + createdId);

        // Verify created
        given()
            .when().get("/api/devices")
            .then()
            .statusCode(200)
            .body("$", hasSize(initialCount + 1))
            .body("find { it.key == 'IT-DEVICE-1' }.key", equalTo("IT-DEVICE-1"));
    }

    @Test
    @Order(6)
    void testUpdateDevice() {
        // Create a dedicated device for update to avoid modifying the seeded TEST device
        Long deviceId = given()
            .contentType(ContentType.JSON)
            .body("{\"key\":\"IT-DEVICE-TO-UPDATE\",\"type\":\"TEST\"}")
            .when()
            .post("/api/devices")
            .then()
            .statusCode(201)
            .extract()
            .jsonPath()
            .getLong("id");

        given()
            .contentType(ContentType.JSON)
            .body("{\"key\":\"IT-DEVICE-UPDATED\",\"type\":\"TEST\"}")
            .pathParam("id", deviceId)
            .when()
            .put("/api/devices/{id}")
            .then()
            .statusCode(200)
            .body("key", equalTo("IT-DEVICE-UPDATED"));

        // Verify WebSocket event was received for update
        EVENT_RECEIVER.verifyReceivedEvent(DeviceDataChangedEvent.class, "\"itemId\":" + deviceId);

        // Verify update
        given()
            .pathParam("id", deviceId)
            .when().get("/api/devices/{id}")
            .then()
            .statusCode(200)
            .body("key", equalTo("IT-DEVICE-UPDATED"));
    }

    @Test
    @Order(7)
    void testUpdateDevice_NotFound() {
        given()
            .contentType(ContentType.JSON)
            .body("{\"key\":\"NOT-EXIST\",\"type\":\"TEST\"}")
            .pathParam("id", 999L)
            .when()
            .put("/api/devices/{id}")
            .then()
            .statusCode(404);
    }

    @Test
    @Order(8)
    void testDeleteDevice() {
        // Create a device to delete
        Long deviceId = given()
            .contentType(ContentType.JSON)
            .body("{\"key\":\"IT-DEVICE-TO-DELETE\",\"type\":\"TEST\"}")
            .when()
            .post("/api/devices")
            .then()
            .statusCode(201)
            .extract()
            .jsonPath()
            .getLong("id");

        // Delete
        given()
            .pathParam("id", deviceId)
            .when()
            .delete("/api/devices/{id}")
            .then()
            .statusCode(204);

        // Verify delete event
        EVENT_RECEIVER.verifyReceivedEvent(DeviceDataChangedEvent.class, "\"itemId\":" + deviceId);

        // Verify it is gone
        given()
            .pathParam("id", deviceId)
            .when().get("/api/devices/{id}")
            .then()
            .statusCode(404);
    }

    @Test
    @Order(9)
    void testDeleteDevice_NotFound() {
        given()
            .pathParam("id", 999L)
            .when()
            .delete("/api/devices/{id}")
            .then()
            .statusCode(404);
    }

    @Test
    @Order(10)
    void testConnectAndDisconnectDevice() {
        ItUtil.connectTestDevice();
        EVENT_RECEIVER.verifyReceivedEvent(DeviceConnectionEvent.class, "\"connected\":true", "\"key\":\"TEST\"");

        // Now disconnect
        ItUtil.disconnectTestDevice();
        EVENT_RECEIVER.verifyReceivedEvent(DeviceConnectionEvent.class, "\"connected\":false", "\"key\":\"TEST\"");
    }

    @Test
    @Order(11)
    void testConnectOtherDeviceIsRejectedWhileConnected() {
        Long otherId = given()
                .contentType(ContentType.JSON)
                .body("{\"key\":\"IT-DEVICE-SWITCH\",\"type\":\"TEST\"}")
                .when().post("/api/devices")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
        ItUtil.connectTestDevice();

        given().contentType(ContentType.JSON).pathParam("id", otherId)
                .when().post("/api/devices/{id}/connect")
                .then().statusCode(500);

        // the first device is still the connected one
        ItUtil.disconnectTestDevice();
    }

    @Test
    @Order(12)
    void testDisconnectSwitchesOffRailVoltage() {
        ItUtil.connectTestDevice();
        ItUtil.enableRailvoltage(EVENT_RECEIVER);

        ItUtil.disconnectTestDevice();

        EVENT_RECEIVER.verifyReceivedEvent(RailVoltageEvent.class, "\"state\":false");
    }
}
