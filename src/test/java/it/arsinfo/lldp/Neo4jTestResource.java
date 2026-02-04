package it.arsinfo.lldp;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.Neo4jContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public class Neo4jTestResource implements QuarkusTestResourceLifecycleManager {

    private static final Logger LOGGER = Logger.getLogger(Neo4jTestResource.class.getName());

    private Neo4jContainer<?> neo4jContainer;

    @Override
    public Map<String, String> start() {
        LOGGER.info("Starting Neo4j testcontainer...");

        neo4jContainer = new Neo4jContainer<>(DockerImageName.parse("neo4j:5.15.0"))
                .withAdminPassword("test")
                .withoutAuthentication(); // Disable auth for easier testing

        neo4jContainer.start();

        LOGGER.info("Neo4j testcontainer started at: " + neo4jContainer.getBoltUrl());

        Map<String, String> config = new HashMap<>();
        config.put("quarkus.neo4j.uri", neo4jContainer.getBoltUrl());
        config.put("quarkus.neo4j.authentication.username", "neo4j");
        config.put("quarkus.neo4j.authentication.password", "test");

        return config;
    }

    @Override
    public void stop() {
        if (neo4jContainer != null) {
            LOGGER.info("Stopping Neo4j testcontainer...");
            neo4jContainer.stop();
        }
    }
}