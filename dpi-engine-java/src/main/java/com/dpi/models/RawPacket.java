package com.dpi.models;

/**
 * Represents raw packet data read from PCAP file
 */
public class RawPacket {
    private long tsSec;
    private long tsUsec;
    private long inclLen;
    private long origLen;
    private byte[] data;

    public RawPacket() {
    }

    public RawPacket(long tsSec, long tsUsec, long inclLen, long origLen, byte[] data) {
        this.tsSec = tsSec;
        this.tsUsec = tsUsec;
        this.inclLen = inclLen;
        this.origLen = origLen;
        this.data = data;
    }

    public long getTsSec() {
        return tsSec;
    }

    public void setTsSec(long tsSec) {
        this.tsSec = tsSec;
    }

    public long getTsUsec() {
        return tsUsec;
    }

    public void setTsUsec(long tsUsec) {
        this.tsUsec = tsUsec;
    }

    public long getInclLen() {
        return inclLen;
    }

    public void setInclLen(long inclLen) {
        this.inclLen = inclLen;
    }

    public long getOrigLen() {
        return origLen;
    }

    public void setOrigLen(long origLen) {
        this.origLen = origLen;
    }

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }
}
