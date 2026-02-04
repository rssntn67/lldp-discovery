package it.arsinfo.lldp;

import java.util.*;

public class NetworkTopology {
    private Set<String> devices = new HashSet<>();
    private List<Connection> connections = new ArrayList<>();

    public void addDevice(String deviceName) {
        devices.add(deviceName);
    }

    public void addConnection(String source, String target) {
        connections.add(new Connection(source, target));
    }

    public Set<String> getDevices() {
        return devices;
    }

    public List<Connection> getConnections() {
        return connections;
    }

    public static class Connection {
        private String source;
        private String target;

        public Connection(String source, String target) {
            this.source = source;
            this.target = target;
        }

        public String getSource() {
            return source;
        }

        public String getTarget() {
            return target;
        }
    }
}