package it.arsinfo.lldp;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

@Path("/api/lldp")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class LldpResource {

    @Inject
    LldpRemoteTableWalker lldpWalker;

    @Inject
    LldpNeo4jService neo4jService;

    /**
     * Discover LLDP neighbors and store in Neo4j
     */
    @POST
    @Path("/discover")
    public Response discoverAndStore(LldpDiscoveryRequest request) {
        try {
            // Walk LLDP table
            List<LldpNeighbor> neighbors = lldpWalker.walkLldpRemoteTable(
                    request.getHost(),
                    request.getCommunity(),
                    request.getPort()
            );

            // Store in Neo4j
            neo4jService.storeLldpNeighbors(request.getDeviceName(), neighbors);

            return Response.ok(Map.of(
                    "message", "Successfully discovered and stored LLDP neighbors",
                    "device", request.getDeviceName(),
                    "neighborsFound", neighbors.size(),
                    "neighbors", neighbors
            )).build();

        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Get all devices
     */
    @GET
    @Path("/devices")
    public Response getAllDevices() {
        try {
            List<String> devices = neo4jService.getAllDevices();
            return Response.ok(devices).build();
        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Get device info
     */
    @GET
    @Path("/devices/{deviceName}")
    public Response getDeviceInfo(@PathParam("deviceName") String deviceName) {
        try {
            DeviceInfo info = neo4jService.getDeviceInfo(deviceName);
            if (info == null) {
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(Map.of("error", "Device not found"))
                        .build();
            }
            return Response.ok(info).build();
        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Get neighbors for a device from Neo4j
     */
    @GET
    @Path("/neighbors/{deviceName}")
    public Response getNeighbors(@PathParam("deviceName") String deviceName) {
        try {
            List<LldpNeighbor> neighbors = neo4jService.getNeighborsForDevice(deviceName);
            return Response.ok(neighbors).build();
        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Get entire network topology
     */
    @GET
    @Path("/topology")
    public Response getTopology() {
        try {
            NetworkTopology topology = neo4jService.getNetworkTopology();
            return Response.ok(topology).build();
        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Delete all LLDP data
     */
    @DELETE
    @Path("/all")
    public Response deleteAll() {
        try {
            neo4jService.deleteAllLldpData();
            return Response.ok(Map.of("message", "All LLDP data deleted")).build();
        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * Delete a specific device
     */
    @DELETE
    @Path("/devices/{deviceName}")
    public Response deleteDevice(@PathParam("deviceName") String deviceName) {
        try {
            neo4jService.deleteDevice(deviceName);
            return Response.ok(Map.of(
                    "message", "Device deleted",
                    "device", deviceName
            )).build();
        } catch (Exception e) {
            return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }
}