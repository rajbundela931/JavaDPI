package com.dpi.models;

/**
 * Utility functions for type conversions and app classification
 */
public class TypeUtils {

    /**
     * Convert MAC address bytes to string representation
     */
    public static String macToString(byte[] mac) {
        if (mac == null || mac.length != 6) {
            return "00:00:00:00:00:00";
        }
        return String.format("%02x:%02x:%02x:%02x:%02x:%02x",
                mac[0] & 0xFF, mac[1] & 0xFF, mac[2] & 0xFF,
                mac[3] & 0xFF, mac[4] & 0xFF, mac[5] & 0xFF);
    }

    /**
     * Classify SNI to AppType based on domain name
     */
    public static AppType sniToAppType(String sni) {
        if (sni == null || sni.isEmpty()) {
            return AppType.UNKNOWN;
        }

        String lowerSni = sni.toLowerCase();

        if (lowerSni.contains("youtube")) return AppType.YOUTUBE;
        if (lowerSni.contains("facebook")) return AppType.FACEBOOK;
        if (lowerSni.contains("google")) return AppType.GOOGLE;
        if (lowerSni.contains("github")) return AppType.GITHUB;
        if (lowerSni.contains("twitter")) return AppType.TWITTER;
        if (lowerSni.contains("tiktok")) return AppType.TIKTOK;
        if (lowerSni.contains("twitch")) return AppType.TWITCH;
        if (lowerSni.contains("netflix")) return AppType.NETFLIX;
        if (lowerSni.contains("amazon")) return AppType.AMAZON;

        return AppType.HTTPS;
    }

    /**
     * Convert bytes to unsigned integer (big-endian, 32-bit)
     */
    public static int bytesToInt(byte[] data, int offset) {
        if (offset + 3 >= data.length) return 0;
        return ((data[offset] & 0xFF) << 24) |
               ((data[offset + 1] & 0xFF) << 16) |
               ((data[offset + 2] & 0xFF) << 8) |
               (data[offset + 3] & 0xFF);
    }

    /**
     * Convert bytes to unsigned short (big-endian, 16-bit)
     */
    public static int bytesToShort(byte[] data, int offset) {
        if (offset + 1 >= data.length) return 0;
        return ((data[offset] & 0xFF) << 8) |
               (data[offset + 1] & 0xFF);
    }

    /**
     * Convert short to bytes (big-endian, 16-bit)
     */
    public static byte[] shortToBytes(int value) {
        return new byte[]{
                (byte) ((value >> 8) & 0xFF),
                (byte) (value & 0xFF)
        };
    }

    /**
     * Convert int to bytes (big-endian, 32-bit)
     */
    public static byte[] intToBytes(long value) {
        return new byte[]{
                (byte) ((value >> 24) & 0xFF),
                (byte) ((value >> 16) & 0xFF),
                (byte) ((value >> 8) & 0xFF),
                (byte) (value & 0xFF)
        };
    }
}
