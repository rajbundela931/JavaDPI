package com.dpi.models;

/**
 * Represents parsed packet with extracted protocol headers
 */
public class ParsedPacket {
    // Layer 2 - Ethernet
    private byte[] srcMac;
    private byte[] destMac;
    private int ethType;

    // Layer 3 - IP
    private byte ipVersion;
    private byte ipHeaderLen;
    private int totalLength;
    private byte ttl;
    private byte protocol;
    private int srcIp;
    private int destIp;

    // Layer 4 - Transport
    private boolean hasTcp;
    private boolean hasUdp;
    private int srcPort;
    private int destPort;
    private long seqNumber;
    private long ackNumber;
    private byte tcpFlags;

    // Payload
    private byte[] payload;

    public ParsedPacket() {
        this.srcMac = new byte[6];
        this.destMac = new byte[6];
        this.payload = new byte[0];
    }

    // Getters and Setters
    public byte[] getSrcMac() {
        return srcMac;
    }

    public void setSrcMac(byte[] srcMac) {
        this.srcMac = srcMac;
    }

    public byte[] getDestMac() {
        return destMac;
    }

    public void setDestMac(byte[] destMac) {
        this.destMac = destMac;
    }

    public int getEthType() {
        return ethType;
    }

    public void setEthType(int ethType) {
        this.ethType = ethType;
    }

    public byte getIpVersion() {
        return ipVersion;
    }

    public void setIpVersion(byte ipVersion) {
        this.ipVersion = ipVersion;
    }

    public byte getIpHeaderLen() {
        return ipHeaderLen;
    }

    public void setIpHeaderLen(byte ipHeaderLen) {
        this.ipHeaderLen = ipHeaderLen;
    }

    public int getTotalLength() {
        return totalLength;
    }

    public void setTotalLength(int totalLength) {
        this.totalLength = totalLength;
    }

    public byte getTtl() {
        return ttl;
    }

    public void setTtl(byte ttl) {
        this.ttl = ttl;
    }

    public byte getProtocol() {
        return protocol;
    }

    public void setProtocol(byte protocol) {
        this.protocol = protocol;
    }

    public int getSrcIp() {
        return srcIp;
    }

    public void setSrcIp(int srcIp) {
        this.srcIp = srcIp;
    }

    public int getDestIp() {
        return destIp;
    }

    public void setDestIp(int destIp) {
        this.destIp = destIp;
    }

    public boolean isHasTcp() {
        return hasTcp;
    }

    public void setHasTcp(boolean hasTcp) {
        this.hasTcp = hasTcp;
    }

    public boolean isHasUdp() {
        return hasUdp;
    }

    public void setHasUdp(boolean hasUdp) {
        this.hasUdp = hasUdp;
    }

    public int getSrcPort() {
        return srcPort;
    }

    public void setSrcPort(int srcPort) {
        this.srcPort = srcPort;
    }

    public int getDestPort() {
        return destPort;
    }

    public void setDestPort(int destPort) {
        this.destPort = destPort;
    }

    public long getSeqNumber() {
        return seqNumber;
    }

    public void setSeqNumber(long seqNumber) {
        this.seqNumber = seqNumber;
    }

    public long getAckNumber() {
        return ackNumber;
    }

    public void setAckNumber(long ackNumber) {
        this.ackNumber = ackNumber;
    }

    public byte getTcpFlags() {
        return tcpFlags;
    }

    public void setTcpFlags(byte tcpFlags) {
        this.tcpFlags = tcpFlags;
    }

    public byte[] getPayload() {
        return payload;
    }

    public void setPayload(byte[] payload) {
        this.payload = payload;
    }

    public int getPayloadLength() {
        return payload != null ? payload.length : 0;
    }
}
