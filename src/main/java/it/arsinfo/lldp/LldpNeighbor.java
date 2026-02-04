package it.arsinfo.lldp;

public class LldpNeighbor {
    private String index;
    private String chassisId;
    private String portId;
    private String portDescription;
    private String systemName;
    private String systemDescription;

    public LldpNeighbor() {}

    public LldpNeighbor(String index) {
        this.index = index;
    }

    // Getters and Setters
    public String getIndex() {
        return index;
    }

    public void setIndex(String index) {
        this.index = index;
    }

    public String getChassisId() {
        return chassisId;
    }

    public void setChassisId(String chassisId) {
        this.chassisId = chassisId;
    }

    public String getPortId() {
        return portId;
    }

    public void setPortId(String portId) {
        this.portId = portId;
    }

    public String getPortDescription() {
        return portDescription;
    }

    public void setPortDescription(String portDescription) {
        this.portDescription = portDescription;
    }

    public String getSystemName() {
        return systemName;
    }

    public void setSystemName(String systemName) {
        this.systemName = systemName;
    }

    public String getSystemDescription() {
        return systemDescription;
    }

    public void setSystemDescription(String systemDescription) {
        this.systemDescription = systemDescription;
    }

    @Override
    public String toString() {
        return "LldpNeighbor{" +
                "index='" + index + '\'' +
                ", chassisId='" + chassisId + '\'' +
                ", portId='" + portId + '\'' +
                ", portDescription='" + portDescription + '\'' +
                ", systemName='" + systemName + '\'' +
                ", systemDescription='" + systemDescription + '\'' +
                '}';
    }
}