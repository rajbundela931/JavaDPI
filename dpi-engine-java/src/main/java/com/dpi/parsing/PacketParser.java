package com.dpi.parsing;

import com.dpi.models.ParsedPacket;
import com.dpi.models.RawPacket;
import com.dpi.models.TypeUtils;

/**
 * Parses network protocol headers from raw packet data
 */
public class PacketParser {
    private static final int ETHERNET_HEADER_LEN = 14;
    private static final int IP_HEADER_MIN_LEN = 20;
    private static final int TCP_HEADER_MIN_LEN = 20;
    private static final int UDP_HEADER_LEN = 8;

    private static final byte PROTOCOL_TCP = 6;
    private static final byte PROTOCOL_UDP = 17;

    /**
     * Parse complete packet from raw data
     */
    public static boolean parse(RawPacket raw, ParsedPacket parsed) {
        byte[] data = raw.getData();
        if (data == null || data.length < ETHERNET_HEADER_LEN) {
            return false;
        }

        // Parse Ethernet header
        if (!parseEthernet(data, parsed)) {
            return false;
        }

        // Parse IP header
        int ipOffset = ETHERNET_HEADER_LEN;
        if (!parseIPv4(data, parsed, ipOffset)) {
            return false;
        }

        // Calculate TCP/UDP offset
        int headerLen = (parsed.getIpHeaderLen() & 0x0F) * 4;  // Lower 4 bits * 4
        int transportOffset = ETHERNET_HEADER_LEN + headerLen;

        // Parse transport layer
        if (parsed.getProtocol() == PROTOCOL_TCP) {
            parseTCP(data, parsed, transportOffset);
        } else if (parsed.getProtocol() == PROTOCOL_UDP) {
            parseUDP(data, parsed, transportOffset);
        }

        // Extract payload
        int payloadOffset = transportOffset;
        if (parsed.isHasTcp()) {
            int tcpHeaderLen = ((data[transportOffset + 12] & 0xF0) >> 4) * 4;  // Data offset field
            payloadOffset = transportOffset + tcpHeaderLen;
        } else if (parsed.isHasUdp()) {
            payloadOffset = transportOffset + UDP_HEADER_LEN;
        }

        if (payloadOffset < data.length) {
            byte[] payload = new byte[data.length - payloadOffset];
            System.arraycopy(data, payloadOffset, payload, 0, payload.length);
            parsed.setPayload(payload);
        }

        return true;
    }

    /**
     * Parse Ethernet header (14 bytes)
     */
    private static boolean parseEthernet(byte[] data, ParsedPacket parsed) {
        if (data.length < ETHERNET_HEADER_LEN) {
            return false;
        }

        // Destination MAC (6 bytes)
        byte[] destMac = new byte[6];
        System.arraycopy(data, 0, destMac, 0, 6);
        parsed.setDestMac(destMac);

        // Source MAC (6 bytes)
        byte[] srcMac = new byte[6];
        System.arraycopy(data, 6, srcMac, 0, 6);
        parsed.setSrcMac(srcMac);

        // EtherType (2 bytes, big-endian)
        int ethType = TypeUtils.bytesToShort(data, 12);
        parsed.setEthType(ethType);

        return ethType == 0x0800;  // IPv4
    }

    /**
     * Parse IPv4 header (20+ bytes)
     */
    private static boolean parseIPv4(byte[] data, ParsedPacket parsed, int offset) {
        if (offset + IP_HEADER_MIN_LEN > data.length) {
            return false;
        }

        // Version and Header Length (byte 0, upper 4 bits = version, lower 4 bits = header length)
        byte versionAndLen = data[offset];
        byte version = (byte) ((versionAndLen >> 4) & 0x0F);
        byte headerLen = (byte) (versionAndLen & 0x0F);

        parsed.setIpVersion(version);
        parsed.setIpHeaderLen(headerLen);

        if (version != 4) {
            return false;  // Not IPv4
        }

        // Total Length (bytes 2-3)
        int totalLen = TypeUtils.bytesToShort(data, offset + 2);
        parsed.setTotalLength(totalLen);

        // TTL (byte 8)
        byte ttl = data[offset + 8];
        parsed.setTtl(ttl);

        // Protocol (byte 9)
        byte protocol = data[offset + 9];
        parsed.setProtocol(protocol);

        // Source IP (bytes 12-15)
        int srcIp = TypeUtils.bytesToInt(data, offset + 12);
        parsed.setSrcIp(srcIp);

        // Destination IP (bytes 16-19)
        int destIp = TypeUtils.bytesToInt(data, offset + 16);
        parsed.setDestIp(destIp);

        return true;
    }

    /**
     * Parse TCP header (20+ bytes)
     */
    private static boolean parseTCP(byte[] data, ParsedPacket parsed, int offset) {
        if (offset + TCP_HEADER_MIN_LEN > data.length) {
            return false;
        }

        // Source Port (bytes 0-1)
        int srcPort = TypeUtils.bytesToShort(data, offset);
        parsed.setSrcPort(srcPort);

        // Destination Port (bytes 2-3)
        int destPort = TypeUtils.bytesToShort(data, offset + 2);
        parsed.setDestPort(destPort);

        // Sequence Number (bytes 4-7)
        long seqNumber = TypeUtils.bytesToInt(data, offset + 4) & 0xFFFFFFFFL;
        parsed.setSeqNumber(seqNumber);

        // Acknowledgment Number (bytes 8-11)
        long ackNumber = TypeUtils.bytesToInt(data, offset + 8) & 0xFFFFFFFFL;
        parsed.setAckNumber(ackNumber);

        // TCP Flags (byte 13)
        byte flags = data[offset + 13];
        parsed.setTcpFlags(flags);

        parsed.setHasTcp(true);
        return true;
    }

    /**
     * Parse UDP header (8 bytes)
     */
    private static boolean parseUDP(byte[] data, ParsedPacket parsed, int offset) {
        if (offset + UDP_HEADER_LEN > data.length) {
            return false;
        }

        // Source Port (bytes 0-1)
        int srcPort = TypeUtils.bytesToShort(data, offset);
        parsed.setSrcPort(srcPort);

        // Destination Port (bytes 2-3)
        int destPort = TypeUtils.bytesToShort(data, offset + 2);
        parsed.setDestPort(destPort);

        parsed.setHasUdp(true);
        return true;
    }
}
