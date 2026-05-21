package com.dpi.io;

import com.dpi.models.RawPacket;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class PcapReader {
    private DataInputStream dis;
    private boolean isLittleEndian = false;

    public boolean open(String filename) {
        try {
            dis = new DataInputStream(new FileInputStream(filename));
            byte[] globalHeader = new byte[24];
            dis.readFully(globalHeader);
            ByteBuffer bb = ByteBuffer.wrap(globalHeader);
            int magic = bb.getInt();
            if (magic == 0xa1b2c3d4 || magic == 0xa1b23c4d) {
                isLittleEndian = false;
            } else {
                bb.order(ByteOrder.LITTLE_ENDIAN);
                int magicLe = bb.getInt(0);
                if (magicLe == 0xa1b2c3d4 || magicLe == 0xa1b23c4d) {
                    isLittleEndian = true;
                } else {
                    System.err.println("Invalid PCAP magic number.");
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            System.err.println("Failed to open PCAP file: " + e.getMessage());
            return false;
        }
    }

    public boolean readNextPacket(RawPacket raw) {
        try {
            byte[] pcapHeader = new byte[16];
            int bytesRead = dis.read(pcapHeader);
            if (bytesRead < 16) return false; 

            ByteBuffer bb = ByteBuffer.wrap(pcapHeader);
            bb.order(isLittleEndian ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
            
            long tsSec = bb.getInt() & 0xFFFFFFFFL;
            long tsUsec = bb.getInt() & 0xFFFFFFFFL;
            int inclLen = bb.getInt();
            int origLen = bb.getInt();

            if (inclLen <= 0 || inclLen > 65536) {
                return false; 
            }

            byte[] packetData = new byte[inclLen];
            dis.readFully(packetData);

            raw.setTsSec(tsSec);
            raw.setTsUsec(tsUsec);
            raw.setInclLen(inclLen);
            raw.setOrigLen(origLen);
            raw.setData(packetData);
            return true;
        } catch (EOFException e) {
            return false; 
        } catch (Exception e) {
            return false;
        }
    }

    public void close() {
        if (dis != null) {
            try { dis.close(); } catch (IOException e) { }
        }
    }
}