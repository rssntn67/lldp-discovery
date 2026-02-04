package it.arsinfo.lldp;


import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.neo4j.driver.Values;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.neo4j.driver.Values.parameters;

@ApplicationScoped
public class LldpNeo4jService {

    @Inject
    Driver neo4jDriver;

    /**
     * Store LLDP neighbor data in Neo4j
     * Creates nodes for devices and relationships between them
     */
    public void storeLldpNeighbors(String sourceDevice, List<LldpNeighbor> neighbors) {
        try (Session session = neo4jDriver.session()) {
            // First, create or update the source device
            createOrUpdateDevice(session, sourceDevice);

            // Then store each neighbor and create relationships
            for (LldpNeighbor neighbor : neighbors) {
                storeNeighborRelationship(session, sourceDevice, neighbor);
            }
        }
    }

    /**
     * Create or update a device node
     */
    private void createOrUpdateDevice(Session session, String deviceName) {
        String cypher = """
            MERGE (d:Device {name: $name})
            ON CREATE SET d.firstSeen = datetime()
            ON MATCH SET d.lastSeen = datetime()
            RETURN d
            """;

        session.run(cypher, parameters("name", deviceName));
    }

    /**
     * Store neighbor relationship with all LLDP data
     */
    private void storeNeighborRelationship(Session session, String sourceDevice, LldpNeighbor neighbor) {
        String cypher = """
            MATCH (source:Device {name: $sourceName})
            MERGE (neighbor:Device {name: $neighborName})
            ON CREATE SET 
                neighbor.firstSeen = datetime(),
                neighbor.chassisId = $chassisId
            ON MATCH SET 
                neighbor.lastSeen = datetime(),
                neighbor.chassisId = $chassisId
            MERGE (source)-[r:CONNECTED_TO]->(neighbor)
            SET 
                r.portId = $portId,
                r.portDescription = $portDescription,
                r.systemDescription = $systemDescription,
                r.index = $index,
                r.lastUpdated = datetime()
            RETURN source, r, neighbor
            """;

        session.run(cypher, parameters(
                "sourceName", sourceDevice,
                "neighborName", neighbor.getSystemName(),
                "chassisId", neighbor.getChassisId(),
                "portId", neighbor.getPortId(),
                "portDescription", neighbor.getPortDescription(),
                "systemDescription", neighbor.getSystemDescription(),
                "index", neighbor.getIndex()
        ));
    }

    /**
     * Get all neighbors for a device
     */
    public List<LldpNeighbor> getNeighborsForDevice(String deviceName) {
        String cypher = """
            MATCH (source:Device {name: $deviceName})-[r:CONNECTED_TO]->(neighbor:Device)
            RETURN neighbor.name as systemName,
                   neighbor.chassisId as chassisId,
                   r.portId as portId,
                   r.portDescription as portDescription,
                   r.systemDescription as systemDescription,
                   r.index as index
            """;

        List<LldpNeighbor> neighbors = new ArrayList<>();

        try (Session session = neo4jDriver.session()) {
            var result = session.run(cypher, parameters("deviceName", deviceName));

            while (result.hasNext()) {
                Record record = result.next();
                LldpNeighbor neighbor = new LldpNeighbor();
                neighbor.setSystemName(record.get("systemName").asString());
                neighbor.setChassisId(record.get("chassisId").asString());
                neighbor.setPortId(record.get("portId").asString());
                neighbor.setPortDescription(record.get("portDescription").asString());
                neighbor.setSystemDescription(record.get("systemDescription").asString());
                neighbor.setIndex(record.get("index").asString());
                neighbors.add(neighbor);
            }
        }

        return neighbors;
    }

    /**
     * Get all devices
     */
    public List<String> getAllDevices() {
        String cypher = "MATCH (d:Device) RETURN d.name as name ORDER BY d.name";

        List<String> devices = new ArrayList<>();

        try (Session session = neo4jDriver.session()) {
            var result = session.run(cypher);

            while (result.hasNext()) {
                Record record = result.next();
                devices.add(record.get("name").asString());
            }
        }

        return devices;
    }

    /**
     * Get the entire network topology
     */
    public NetworkTopology getNetworkTopology() {
        String cypher = """
            MATCH (d:Device)
            OPTIONAL MATCH (d)-[r:CONNECTED_TO]->(neighbor:Device)
            RETURN d.name as deviceName, 
                   collect(neighbor.name) as neighbors
            """;

        NetworkTopology topology = new NetworkTopology();

        try (Session session = neo4jDriver.session()) {
            var result = session.run(cypher);

            while (result.hasNext()) {
                Record record = result.next();
                String deviceName = record.get("deviceName").asString();
                topology.addDevice(deviceName);

                List<Object> neighbors = record.get("neighbors").asList();
                for (Object neighbor : neighbors) {
                    if (neighbor != null && !neighbor.equals(Values.NULL)) {
                        topology.addConnection(deviceName, neighbor.toString());
                    }
                }
            }
        }

        return topology;
    }

    /**
     * Get device details with connection count
     */
    public DeviceInfo getDeviceInfo(String deviceName) {
        String cypher = """
            MATCH (d:Device {name: $deviceName})
            OPTIONAL MATCH (d)-[r:CONNECTED_TO]->()
            RETURN d.name as name,
                   d.chassisId as chassisId,
                   d.firstSeen as firstSeen,
                   d.lastSeen as lastSeen,
                   count(r) as connectionCount
            """;

        try (Session session = neo4jDriver.session()) {
            var result = session.run(cypher, parameters("deviceName", deviceName));

            if (result.hasNext()) {
                Record record = result.next();
                DeviceInfo info = new DeviceInfo();
                info.setName(record.get("name").asString());

                if (!record.get("chassisId").isNull()) {
                    info.setChassisId(record.get("chassisId").asString());
                }
                if (!record.get("firstSeen").isNull()) {
                    info.setFirstSeen(record.get("firstSeen").toString());
                }
                if (!record.get("lastSeen").isNull()) {
                    info.setLastSeen(record.get("lastSeen").toString());
                }
                info.setConnectionCount(record.get("connectionCount").asInt());

                return info;
            }
        }

        return null;
    }

    /**
     * Delete all LLDP data
     */
    public void deleteAllLldpData() {
        String cypher = """
            MATCH (d:Device)
            DETACH DELETE d
            """;

        try (Session session = neo4jDriver.session()) {
            session.run(cypher);
        }
    }

    /**
     * Delete neighbors for a specific device
     */
    public void deleteNeighborsForDevice(String deviceName) {
        String cypher = """
            MATCH (source:Device {name: $deviceName})-[r:CONNECTED_TO]->()
            DELETE r
            """;

        try (Session session = neo4jDriver.session()) {
            session.run(cypher, parameters("deviceName", deviceName));
        }
    }

    /**
     * Delete a specific device and all its relationships
     */
    public void deleteDevice(String deviceName) {
        String cypher = """
            MATCH (d:Device {name: $deviceName})
            DETACH DELETE d
            """;

        try (Session session = neo4jDriver.session()) {
            session.run(cypher, parameters("deviceName", deviceName));
        }
    }
}