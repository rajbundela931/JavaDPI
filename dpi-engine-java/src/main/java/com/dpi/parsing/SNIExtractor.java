package com.dpi.parsing;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class SNIExtractor {

    /**
     * Checks if the payload is a TLS Client Hello message.
     */
    public static boolean isTLSClientHello(byte[] payload) {
        if (payload == null || payload.length < 6) return false;
        return payload[0] == 0x16 && payload[5] == 0x01;
    }

    /**
     * Extracts the SNI (Server Name Indication) from a TLS Client Hello payload.
     * CHANGED: Now correctly returns Optional<String> instead of String.
     */
    public static Optional<String> extractTLS(byte[] payload) {
        if (!isTLSClientHello(payload)) {
            return Optional.empty();
        }
        return extractSNIFromClientHello(payload);
    }

    /**
     * Deep inspection to find the domain string.
     * CHANGED: Now correctly returns Optional<String>.
     */
    private static Optional<String> extractSNIFromClientHello(byte[] payload) {
        try {
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            buffer.order(ByteOrder.BIG_ENDIAN);

            int offset = 43; 
            if (offset >= payload.length) return Optional.empty();

            int sessionLen = buffer.get(offset) & 0xFF;
            offset += 1 + sessionLen;

            if (offset + 2 > payload.length) return Optional.empty();
            int cipherLen = buffer.getShort(offset) & 0xFFFF;
            offset += 2 + cipherLen;

            if (offset >= payload.length) return Optional.empty();
            int compLen = buffer.get(offset) & 0xFF;
            offset += 1 + compLen;

            if (offset + 2 > payload.length) return Optional.empty();
            int extLen = buffer.getShort(offset) & 0xFFFF;
            offset += 2;

            int extEnd = offset + extLen;

            while (offset + 4 <= extEnd && offset + 4 <= payload.length) {
                int extType = buffer.getShort(offset) & 0xFFFF;
                int extDataLen = buffer.getShort(offset + 2) & 0xFFFF;
                offset += 4;

                if (extType == 0x0000) { // SNI Extension detected
                    if (offset + 3 > payload.length) return Optional.empty();
                    
                    int sniListLen = buffer.getShort(offset) & 0xFFFF;
                    int sniType = buffer.get(offset + 2) & 0xFF; 
                    
                    if (sniType == 0x00) {
                        int sniLen = buffer.getShort(offset + 3) & 0xFFFF;
                        if (offset + 5 + sniLen > payload.length) return Optional.empty();

                        byte[] sniBytes = new byte[sniLen];
                        System.arraycopy(payload, offset + 5, sniBytes, 0, sniLen);
                        return Optional.of(new String(sniBytes, StandardCharsets.UTF_8));
                    }
                }
                offset += extDataLen;
            }
        } catch (Exception e) {
            // Safely catch any malformed byte out-of-bounds exceptions
            return Optional.empty();
        }
        return Optional.empty();
    }

    /**
     * Extracts the Host header from an HTTP payload.
     * CHANGED: Now correctly returns Optional<String>.
     */
    public static Optional<String> extractHTTP(byte[] payload) {
        if (payload == null || payload.length == 0) return Optional.empty();
        
        try {
            String data = new String(payload, StandardCharsets.UTF_8);
            String[] lines = data.split("\r\n");
            
            for (String line : lines) {
                if (line.toLowerCase().startsWith("host: ")) {
                    return Optional.of(line.substring(6).trim());
                }
            }
        } catch (Exception e) {
            return Optional.empty();
        }
        return Optional.empty();
    }
}