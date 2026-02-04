package it.arsinfo.lldp;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@QuarkusTestResource(Neo4jTestResource.class)
class LldpResourceTest {

    @Inject
    LldpNeo4jService neo4jService;

    @BeforeEach
    void cleanup() {
        neo4jService.deleteAllLldpData();
    }

    @Test
    void testGetAllDevices() {
        given()
                .when()
                .get("/api/lldp/devices")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("size()", is(0));
    }

    @Test
    void testGetDeviceInfo() {
        // Given - store a device first
        LldpNeighbor neighbor = new LldpNeighbor();
        neighbor.setSystemName("neighbor-01");
        neighbor.setChassisId("00:11:22:33:44:55");
        neo4jService.storeLldpNeighbors("test-device", java.util.List.of(neighbor));

        // When/Then
        given()
                .when()
                .get("/api/lldp/devices/test-device")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("name", is("test-device"))
                .body("connectionCount", is(1));
    }

    @Test
    void testGetDeviceInfoNotFound() {
        given()
                .when()
                .get("/api/lldp/devices/non-existent")
                .then()
                .statusCode(404);
    }

    @Test
    void testGetTopology() {
        // Given
        LldpNeighbor neighbor = new LldpNeighbor();
        neighbor.setSystemName("neighbor-01");
        neighbor.setChassisId("00:11:22:33:44:55");
        neo4jService.storeLldpNeighbors("device-01", java.util.List.of(neighbor));

        // When/Then
        given()
                .when()
                .get("/api/lldp/topology")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("devices.size()", greaterThanOrEqualTo(2))
                .body("connections.size()", greaterThanOrEqualTo(1));
    }

    @Test
    void testDeleteDevice() {
        // Given
        LldpNeighbor neighbor = new LldpNeighbor();
        neighbor.setSystemName("neighbor-01");
        neo4jService.storeLldpNeighbors("device-to-delete", java.util.List.of(neighbor));

        // When/Then
        given()
                .when()
                .delete("/api/lldp/devices/device-to-delete")
                .then()
                .statusCode(200)
                .body("message", is("Device deleted"));

        // Verify deletion
        given()
                .when()
                .get("/api/lldp/devices/device-to-delete")
                .then()
                .statusCode(404);
    }

    @Test
    void testDeleteAll() {
        // Given
        LldpNeighbor neighbor = new LldpNeighbor();
        neighbor.setSystemName("neighbor-01");
        neo4jService.storeLldpNeighbors("device-01", java.util.List.of(neighbor));

        // When/Then
        given()
                .when()
                .delete("/api/lldp/all")
                .then()
                .statusCode(200)
                .body("message", is("All LLDP data deleted"));

        // Verify all data deleted
        given()
                .when()
                .get("/api/lldp/devices")
                .then()
                .statusCode(200)
                .body("size()", is(0));
    }
}