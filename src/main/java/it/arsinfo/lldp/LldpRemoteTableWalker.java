package it.arsinfo.lldp;

import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.RouteBuilder;
import org.snmp4j.PDU;
import org.snmp4j.event.ResponseEvent;
import org.snmp4j.smi.OID;
import org.snmp4j.smi.VariableBinding;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.*;

@ApplicationScoped
public class LldpRemoteTableWalker {

    // LLDP MIB OIDs
    private static final String LLDP_REM_TABLE = "1.0.8802.1.1.2.1.4.1";
    private static final String LLDP_REM_CHASSIS_ID = "1.0.8802.1.1.2.1.4.1.1.5";
    private static final String LLDP_REM_PORT_ID = "1.0.8802.1.1.2.1.4.1.1.7";
    private static final String LLDP_REM_PORT_DESC = "1.0.8802.1.1.2.1.4.1.1.8";
    private static final String LLDP_REM_SYS_NAME = "1.0.8802.1.1.2.1.4.1.1.9";
    private static final String LLDP_REM_SYS_DESC = "1.0.8802.1.1.2.1.4.1.1.10";

    @Inject
    CamelContext camelContext;

    @Inject
    ProducerTemplate producerTemplate;

    /**
     * Walk the LLDP remote table and return all neighbors
     */
    public List<LldpNeighbor> walkLldpRemoteTable(String host, String community, int port) {
        List<LldpNeighbor> neighbors = new ArrayList<>();

        try {
            String snmpUrl = String.format(
                    "snmp://%s:%d?protocol=udp&type=GET_NEXT&snmpVersion=1&snmpCommunity=%s&oids=%s",
                    host, port, community, LLDP_REM_TABLE
            );

            // Walk the table
            Map<String, LldpNeighbor> neighborMap = new HashMap<>();

            // Get all entries
            walkOid(snmpUrl, LLDP_REM_CHASSIS_ID, neighborMap, (neighbor, value, index) ->
                    neighbor.setChassisId(value));
            walkOid(snmpUrl, LLDP_REM_PORT_ID, neighborMap, (neighbor, value, index) ->
                    neighbor.setPortId(value));
            walkOid(snmpUrl, LLDP_REM_PORT_DESC, neighborMap, (neighbor, value, index) ->
                    neighbor.setPortDescription(value));
            walkOid(snmpUrl, LLDP_REM_SYS_NAME, neighborMap, (neighbor, value, index) ->
                    neighbor.setSystemName(value));
            walkOid(snmpUrl, LLDP_REM_SYS_DESC, neighborMap, (neighbor, value, index) ->
                    neighbor.setSystemDescription(value));

            neighbors.addAll(neighborMap.values());

        } catch (Exception e) {
            throw new RuntimeException("Failed to walk LLDP remote table", e);
        }

        return neighbors;
    }

    private void walkOid(String baseUrl, String oid, Map<String, LldpNeighbor> neighborMap,
                         NeighborSetter setter) {
        String currentOid = oid;
        boolean continueWalk = true;

        while (continueWalk) {
            String snmpUrl = baseUrl.replace(LLDP_REM_TABLE, currentOid);

            try {
                ResponseEvent event = producerTemplate.requestBody(snmpUrl, null, ResponseEvent.class);

                if (event != null && event.getResponse() != null) {
                    PDU pdu = event.getResponse();

                    if (pdu.getVariableBindings().isEmpty()) {
                        break;
                    }

                    VariableBinding vb = pdu.getVariableBindings().getFirst();
                    String responseOid = vb.getOid().toString();

                    // Check if we're still in the target subtree
                    if (!responseOid.startsWith(oid)) {
                        break;
                    }

                    // Extract index from OID (everything after the base OID)
                    String index = responseOid.substring(oid.length() + 1);

                    // Get or create neighbor
                    LldpNeighbor neighbor = neighborMap.computeIfAbsent(index,
                            k -> new LldpNeighbor(index));

                    // Set the value using the provided setter
                    String value = vb.getVariable().toString();
                    setter.set(neighbor, value, index);

                    currentOid = responseOid;
                } else {
                    break;
                }
            } catch (Exception e) {
                continueWalk = false;
            }
        }
    }

    @FunctionalInterface
    private interface NeighborSetter {
        void set(LldpNeighbor neighbor, String value, String index);
    }
}