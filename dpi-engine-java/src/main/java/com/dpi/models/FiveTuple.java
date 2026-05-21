package com.dpi.models;

import java.util.Objects;

/**
 * Represents a unique flow identifier: the five-tuple
 * (src_ip, dst_ip, src_port, dst_port, protocol)
 */
public class FiveTuple {
    private final int srcIp;
    private final int dstIp;
    private final int srcPort;
    private final int dstPort;
    private final byte protocol;

    public FiveTuple(int srcIp, int dstIp, int srcPort, int dstPort, byte protocol) {
        this.srcIp = srcIp;
        this.dstIp = dstIp;
        this.srcPort = srcPort;
        this.dstPort = dstPort;
        this.protocol = protocol;
    }

    public int getSrcIp() {
        return srcIp;
    }

    public int getDstIp() {
        return dstIp;
    }

    public int getSrcPort() {
        return srcPort;
    }

    public int getDstPort() {
        return dstPort;
    }

    public byte getProtocol() {
        return protocol;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FiveTuple that = (FiveTuple) o;
        return srcIp == that.srcIp &&
                dstIp == that.dstIp &&
                srcPort == that.srcPort &&
                dstPort == that.dstPort &&
                protocol == that.protocol;
    }

    @Override
    public int hashCode() {
        return Objects.hash(srcIp, dstIp, srcPort, dstPort, protocol);
    }

    @Override
    public String toString() {
        return ipToString(srcIp) + ":" + srcPort + " -> " +
               ipToString(dstIp) + ":" + dstPort + " [" + protocol + "]";
    }

    /**
     * Convert 32-bit integer IP to dotted decimal notation
     */
    public static String ipToString(int ip) {
        return ((ip >> 24) & 0xFF) + "." +
               ((ip >> 16) & 0xFF) + "." +
               ((ip >> 8) & 0xFF) + "." +
               (ip & 0xFF);
    }

    /**
     * Convert dotted decimal notation to 32-bit integer IP
     */
    public static int stringToIp(String ipStr) {
        String[] parts = ipStr.split("\\.");
        if (parts.length != 4) throw new IllegalArgumentException("Invalid IP: " + ipStr);
        int ip = 0;
        for (String part : parts) {
            ip = (ip << 8) | (Integer.parseInt(part) & 0xFF);
        }
        return ip;
    }
}
