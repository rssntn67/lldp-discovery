package it.arsinfo.lldp;


import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@QuarkusTestResource(Neo4jTestResource.class)
class LldpNeo4jServiceTest {

    @Inject
    LldpNeo4jService neo4jService;

    @BeforeEach
    void cleanup() {
        // Clean database before each test
        neo4jService.deleteAllLldpData();
    }

    @Test
    void testStoreAndRetrieveLldpNeighbors() {
        // Given
        String sourceDevice = "switch-01";
        List<LldpNeighbor> neighbors = List.of(
                createNeighbor("switch-02", "00:11:22:33:44:55", "Gi0/1"),
                createNeighbor("switch-03", "AA:BB:CC:DD:EE:FF", "Gi0/2")
        );

        // When
        neo4jService.storeLldpNeighbors(sourceDevice, neighbors);

        // Then
        List<LldpNeighbor> retrieved = neo4jService.getNeighborsForDevice(sourceDevice);
        assertEquals(2, retrieved.size());
    }

    @Test
    void testGetAllDevices() {
        // Given
        neo4jService.storeLldpNeighbors("switch-01", List.of(
                createNeighbor("switch-02", "00:11:22:33:44:55", "Gi0/1")
        ));

        // When
        List<String> devices = neo4jService.getAllDevices();

        // Then
        assertTrue(devices.contains("switch-01"));
        assertTrue(devices.contains("switch-02"));
    }

    @Test
    void testGetDeviceInfo() {
        // Given
        String deviceName = "test-switch";
        neo4jService.storeLldpNeighbors(deviceName, List.of(
                createNeighbor("neighbor-01", "00:11:22:33:44:55", "Gi0/1")
        ));

        // When
        DeviceInfo info = neo4jService.getDeviceInfo(deviceName);

        // Then
        assertNotNull(info);
        assertEquals(deviceName, info.getName());
        assertEquals(1, info.getConnectionCount());
    }

    @Test
    void testGetNetworkTopology() {
        // Given
        neo4jService.storeLldpNeighbors("switch-01", List.of(
                createNeighbor("switch-02", "00:11:22:33:44:55", "Gi0/1")
        ));
        neo4jService.storeLldpNeighbors("switch-02", List.of(
                createNeighbor("switch-03", "AA:BB:CC:DD:EE:FF", "Gi0/1")
        ));

        // When
        NetworkTopology topology = neo4jService.getNetworkTopology();

        // Then
        assertEquals(3, topology.getDevices().size());
        assertEquals(2, topology.getConnections().size());
    }

    @Test
    void testDeleteDevice() {
        // Given
        String deviceName = "switch-to-delete";
        neo4jService.storeLldpNeighbors(deviceName, List.of(
                createNeighbor("neighbor-01", "00:11:22:33:44:55", "Gi0/1")
        ));

        // When
        neo4jService.deleteDevice(deviceName);

        // Then
        DeviceInfo info = neo4jService.getDeviceInfo(deviceName);
        assertNull(info);
    }

    @Test
    void testDeleteAllLldpData() {
        // Given
        neo4jService.storeLldpNeighbors("switch-01", List.of(
                createNeighbor("switch-02", "00:11:22:33:44:55", "Gi0/1")
        ));

        // When
        neo4jService.deleteAllLldpData();

        // Then
        List<String> devices = neo4jService.getAllDevices();
        assertTrue(devices.isEmpty());
    }

    private LldpNeighbor createNeighbor(String name, String chassisId, String portId) {
        LldpNeighbor neighbor = new LldpNeighbor();
        neighbor.setSystemName(name);
        neighbor.setChassisId(chassisId);
        neighbor.setPortId(portId);
        neighbor.setPortDescription("Port " + portId);
        neighbor.setSystemDescription("Test Device");
        neighbor.setIndex("1.2.3");
        return neighbor;
    }
}