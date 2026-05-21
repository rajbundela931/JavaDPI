package com.dpi.models;

/**
 * Enumeration for different application types that can be identified via DPI
 */
public enum AppType {
    UNKNOWN("Unknown"),
    HTTP("HTTP"),
    HTTPS("HTTPS"),
    DNS("DNS"),
    GOOGLE("Google"),
    YOUTUBE("YouTube"),
    FACEBOOK("Facebook"),
    GITHUB("GitHub"),
    TWITTER("Twitter"),
    TIKTOK("TikTok"),
    TWITCH("Twitch"),
    NETFLIX("Netflix"),
    AMAZON("Amazon"),
    SSL_TLS("SSL/TLS");

    private final String displayName;

    AppType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
