package it.arsinfo.lldp;

public class LldpDiscoveryRequest {
    private String deviceName;  // Logical name for the source device
    private String host;
    private int port = 161;
    private String community = "public";

    public LldpDiscoveryRequest() {}

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getCommunity() {
        return community;
    }

    public void setCommunity(String community) {
        this.community = community;
    }
}