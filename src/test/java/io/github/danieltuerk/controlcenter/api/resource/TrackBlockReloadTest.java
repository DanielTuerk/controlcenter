package io.github.danieltuerk.controlcenter.api.resource;

import io.github.danieltuerk.controlcenter.api.ItUtil;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * A changed track block must be used without a restart.
 */
@QuarkusTest
class TrackBlockReloadTest {

    private static final int CONSTRUCTION_ID = 40001;
    private static final int TRACK_BLOCK_ID = 1601;
    private static final String ADJUST_TYPE_OF_BLOCK_STRAIGHT =
            "find { it.id == 20801 }.middleTrackBlock.drivingLevelAdjustType";


    @Test
    void updatedTrackBlockIsReloaded() {
        ItUtil.setCurrentConstruction(CONSTRUCTION_ID);
        final Map<String, Object> original = given()
                .when().get("/api/track-block/{id}", TRACK_BLOCK_ID)
                .then().statusCode(200)
                .extract().jsonPath().getMap("$");
        // fill the cache of the track
        assertAdjustTypeOfTrack("NONE");

        final var changed = new java.util.HashMap<>(original);
        changed.put("drivingLevelAdjustType", "ENTER");
        update(changed);
        try {
            assertAdjustTypeOfTrack("ENTER");
        } finally {
            update(original);
        }
    }

    @Test
    void drivingLevelPercentOutOfRangeIsRejected() {
        ItUtil.setCurrentConstruction(CONSTRUCTION_ID);
        for (int percent : new int[]{19, 201}) {
            given().contentType(ContentType.JSON).body(Map.of("forwardDrivingLevelPercent", percent))
                    .when().put("/api/track-block/{id}", TRACK_BLOCK_ID)
                    .then().statusCode(400);
        }
    }

    private static void update(Map<String, Object> trackBlock) {
        given().contentType(ContentType.JSON).body(trackBlock)
                .when().put("/api/track-block/{id}", TRACK_BLOCK_ID)
                .then().statusCode(200);
    }

    private static void assertAdjustTypeOfTrack(String expected) {
        given().when().get("/api/track")
                .then().statusCode(200)
                .body(ADJUST_TYPE_OF_BLOCK_STRAIGHT, equalTo(expected));
    }
}
