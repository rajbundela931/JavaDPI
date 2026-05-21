package com.dpi.models;

/**
 * Represents a network flow with associated metadata
 */
public class Flow {
    private final FiveTuple tuple;
    private String sni;                    // Server Name Indication
    private String httpHost;               // HTTP Host header
    private AppType appType;
    private boolean blocked;
    private long packetCount;
    private long byteCount;
    private long firstSeen;               // Timestamp
    private long lastSeen;                // Timestamp

    public Flow(FiveTuple tuple) {
        this.tuple = tuple;
        this.sni = "";
        this.httpHost = "";
        this.appType = AppType.UNKNOWN;
        this.blocked = false;
        this.packetCount = 0;
        this.byteCount = 0;
        this.firstSeen = System.currentTimeMillis();
        this.lastSeen = System.currentTimeMillis();
    }

    // Getters and Setters
    public FiveTuple getTuple() {
        return tuple;
    }

    public String getSni() {
        return sni;
    }

    public void setSni(String sni) {
        this.sni = sni;
    }

    public String getHttpHost() {
        return httpHost;
    }

    public void setHttpHost(String httpHost) {
        this.httpHost = httpHost;
    }

    public AppType getAppType() {
        return appType;
    }

    public void setAppType(AppType appType) {
        this.appType = appType;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public long getPacketCount() {
        return packetCount;
    }

    public void incrementPacketCount() {
        this.packetCount++;
    }

    public long getByteCount() {
        return byteCount;
    }

    public void addByteCount(long bytes) {
        this.byteCount += bytes;
    }

    public long getFirstSeen() {
        return firstSeen;
    }

    public void setFirstSeen(long firstSeen) {
        this.firstSeen = firstSeen;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }

    @Override
    public String toString() {
        return "Flow{" +
                "tuple=" + tuple +
                ", sni='" + sni + '\'' +
                ", appType=" + appType +
                ", blocked=" + blocked +
                ", packets=" + packetCount +
                ", bytes=" + byteCount +
                '}';
    }
}
