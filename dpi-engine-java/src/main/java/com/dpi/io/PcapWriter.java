package com.dpi.io;

import com.dpi.models.TypeUtils;

import java.io.*;

/**
 * Writes packets to PCAP format files
 */
public class PcapWriter {
    private static final long PCAP_MAGIC_NUMBER = 0xA1B2C3D4L;

    private RandomAccessFile file;
    private boolean isOpen;

    public PcapWriter() {
        this.isOpen = false;
    }

    /**
     * Create and open PCAP file for writing
     */
    public boolean open(String filename) {
        try {
            file = new RandomAccessFile(filename, "rw");
            isOpen = true;
            return writeGlobalHeader();
        } catch (IOException e) {
            System.err.println("Error creating PCAP file: " + e.getMessage());
            return false;
        }
    }

    /**
     * Write PCAP global header
     */
    private boolean writeGlobalHeader() {
        try {
            // Magic number
            file.write(TypeUtils.intToBytes(PCAP_MAGIC_NUMBER));

            // Version major/minor (2.4)
            file.write(TypeUtils.shortToBytes(2));
            file.write(TypeUtils.shortToBytes(4));

            // Thiszone (0)
            file.write(TypeUtils.intToBytes(0));

            // Sigfigs (0)
            file.write(TypeUtils.intToBytes(0));

            // Snaplen (65535)
            file.write(TypeUtils.intToBytes(65535));

            // Network (1 = Ethernet)
            file.write(TypeUtils.intToBytes(1));

            return true;
        } catch (IOException e) {
            System.err.println("Error writing PCAP header: " + e.getMessage());
            return false;
        }
    }

    /**
     * Write a packet to the PCAP file
     */
    public boolean writePacket(long tsSec, long tsUsec, byte[] data) {
        if (!isOpen || file == null) {
            return false;
        }

        try {
            // Write packet header
            file.write(TypeUtils.intToBytes(tsSec));
            file.write(TypeUtils.intToBytes(tsUsec));
            file.write(TypeUtils.intToBytes(data.length));  // inclLen
            file.write(TypeUtils.intToBytes(data.length));  // origLen

            // Write packet data
            file.write(data);

            return true;
        } catch (IOException e) {
            System.err.println("Error writing packet: " + e.getMessage());
            return false;
        }
    }

    /**
     * Close PCAP file
     */
    public void close() {
        if (file != null) {
            try {
                file.close();
                isOpen = false;
            } catch (IOException e) {
                System.err.println("Error closing PCAP file: " + e.getMessage());
            }
        }
    }

    public boolean isOpen() {
        return isOpen;
    }
}
