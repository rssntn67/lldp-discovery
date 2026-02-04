package it.arsinfo.lldp;

import org.snmp4j.TransportMapping;
import org.snmp4j.agent.BaseAgent;
import org.snmp4j.agent.CommandProcessor;
import org.snmp4j.agent.mo.MOAccessImpl;
import org.snmp4j.agent.mo.MOScalar;
import org.snmp4j.agent.mo.MOTableRow;
import org.snmp4j.agent.mo.snmp.RowStatus;
import org.snmp4j.agent.mo.snmp.SnmpCommunityMIB;
import org.snmp4j.agent.mo.snmp.SnmpNotificationMIB;
import org.snmp4j.agent.mo.snmp.SnmpTargetMIB;
import org.snmp4j.agent.mo.snmp.StorageType;
import org.snmp4j.agent.mo.snmp.VacmMIB;
import org.snmp4j.agent.request.SubRequest;
import org.snmp4j.agent.security.MutableVACM;
import org.snmp4j.mp.MPv3;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.security.SecurityLevel;
import org.snmp4j.security.SecurityModel;
import org.snmp4j.security.USM;
import org.snmp4j.smi.*;
import org.snmp4j.transport.DefaultUdpTransportMapping;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

public class MockSnmpAgentFromFile extends BaseAgent {

    private static final Logger LOGGER = Logger.getLogger(MockSnmpAgentFromFile.class.getName());

    private String address;
    private int port;
    private Map<OID, Variable> oidMap;

    public MockSnmpAgentFromFile(String address, int port, String snmpWalkFile) throws IOException {
        super(new File("target/snmp-agent-conf"),
                new File("target/snmp-agent-data"),
                new CommandProcessor(new OctetString(MPv3.createLocalEngineID())));
        this.address = address;
        this.port = port;
        this.oidMap = new TreeMap<>();

        // Load data from file
        loadSnmpWalkData(snmpWalkFile);
    }

    private void loadSnmpWalkData(String resourcePath) throws IOException {
        LOGGER.info("Loading SNMP walk data from: " + resourcePath);

        List<VariableBinding> bindings = SnmpWalkParser.parseSnmpWalk(resourcePath);

        for (VariableBinding vb : bindings) {
            oidMap.put(vb.getOid(), vb.getVariable());
        }

        LOGGER.info("Loaded " + oidMap.size() + " OID mappings");
    }

    @Override
    protected void registerManagedObjects() {
        try {
            // Register a custom MOScalar for each OID
            for (Map.Entry<OID, Variable> entry : oidMap.entrySet()) {
                registerManagedObject(new StaticMOScalar(entry.getKey(), entry.getValue()));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to register managed objects", e);
        }
    }

    @Override
    protected void unregisterManagedObjects() {

    }

    private void registerManagedObject(StaticMOScalar staticMOScalar) {
    }

    /**
     * Custom MOScalar that returns a static value
     */
    private static class StaticMOScalar extends MOScalar<Variable> {
        private final Variable value;

        public StaticMOScalar(OID oid, Variable value) {
            super(oid, MOAccessImpl.ACCESS_READ_ONLY, value);
            this.value = value;
        }

        @Override
        public Variable getValue() {
            return value;
        }

        @Override
        public int isValueOK(SubRequest request) {
            return SnmpConstants.SNMP_ERROR_SUCCESS;
        }
    }

    @Override
    protected void addCommunities(SnmpCommunityMIB communityMIB) {
        Variable[] com2sec = new Variable[]{
                new OctetString("public"),
                new OctetString("public"),
                getAgent().getContextEngineID(),
                new OctetString(),
                new OctetString(),
                new Integer32(StorageType.nonVolatile),
                new Integer32(RowStatus.active)
        };

        MOTableRow row = communityMIB.getSnmpCommunityEntry().createRow(
                new OctetString("public2public").toSubIndex(true), com2sec);
        communityMIB.getSnmpCommunityEntry().addRow(row);
    }

    @Override
    protected void addViews(VacmMIB vacm) {
        vacm.addGroup(SecurityModel.SECURITY_MODEL_SNMPv2c,
                new OctetString("public"),
                new OctetString("v1v2group"),
                StorageType.nonVolatile);

        vacm.addAccess(new OctetString("v1v2group"),
                new OctetString(),
                SecurityModel.SECURITY_MODEL_ANY,
                SecurityLevel.NOAUTH_NOPRIV,
                MutableVACM.VACM_MATCH_EXACT,
                new OctetString("fullReadView"),
                new OctetString("fullWriteView"),
                new OctetString("fullNotifyView"),
                StorageType.nonVolatile);

        vacm.addViewTreeFamily(new OctetString("fullReadView"),
                new OID("1"),
                new OctetString(),
                VacmMIB.vacmViewIncluded,
                StorageType.nonVolatile);
    }

    @Override
    protected void addNotificationTargets(SnmpTargetMIB targetMIB,
                                          SnmpNotificationMIB notificationMIB) {
        // Not needed
    }

    @Override
    protected void addUsmUser(USM usm) {
        // Not needed
    }

    @Override
    protected void initTransportMappings() throws IOException {
        transportMappings = new TransportMapping[1];
        Address addr = GenericAddress.parse("udp:" + address + "/" + port);
        transportMappings[0] = new DefaultUdpTransportMapping((UdpAddress) addr);
    }

    public void start() throws IOException {
        init();
        addShutdownHook();
        getServer().addContext(new OctetString());
        finishInit();
        run();
        sendColdStartNotification();
    }

    public void stop() {
        super.stop();
    }

    public int getLoadedOidCount() {
        return oidMap.size();
    }
}