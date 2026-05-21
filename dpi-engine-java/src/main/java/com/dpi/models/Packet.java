package com.dpi.models;

/**
 * Represents a packet with its five-tuple flow identifier
 */
public class Packet {
    private FiveTuple tuple;
    private long tsSec;
    private long tsUsec;
    private byte[] data;
    private long length;
    private long originalLength;

    public Packet(FiveTuple tuple, long tsSec, long tsUsec, byte[] data, long length, long originalLength) {
        this.tuple = tuple;
        this.tsSec = tsSec;
        this.tsUsec = tsUsec;
        this.data = data;
        this.length = length;
        this.originalLength = originalLength;
    }

    public FiveTuple getTuple() {
        return tuple;
    }

    public void setTuple(FiveTuple tuple) {
        this.tuple = tuple;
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

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }

    public long getLength() {
        return length;
    }

    public void setLength(long length) {
        this.length = length;
    }

    public long getOriginalLength() {
        return originalLength;
    }

    public void setOriginalLength(long originalLength) {
        this.originalLength = originalLength;
    }

    @Override
    public String toString() {
        return "Packet{" +
                "tuple=" + tuple +
                ", length=" + length +
                '}';
    }
}
