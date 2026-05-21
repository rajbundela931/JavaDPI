package com.dpi.engine;

import com.dpi.models.AppType;

import java.util.*;

/**
 * Manages blocking rules for IPs, apps, and domains
 */
public class RuleManager {
    private final Set<Integer> blockedIps;
    private final Set<AppType> blockedApps;
    private final Set<String> blockedDomains;

    public RuleManager() {
        this.blockedIps = Collections.synchronizedSet(new HashSet<>());
        this.blockedApps = Collections.synchronizedSet(new HashSet<>());
        this.blockedDomains = Collections.synchronizedSet(new HashSet<>());
    }

    /**
     * Add IP to blocked list
     */
    public void blockIP(int ip) {
        blockedIps.add(ip);
    }

    /**
     * Add app type to blocked list
     */
    public void blockApp(AppType app) {
        blockedApps.add(app);
    }

    /**
     * Add domain to blocked list (substring matching)
     */
    public void blockDomain(String domain) {
        blockedDomains.add(domain.toLowerCase());
    }

    /**
     * Check if traffic should be blocked
     */
    public boolean isBlocked(int srcIp, AppType appType, String sni) {
        // Check IP blacklist
        if (blockedIps.contains(srcIp)) {
            return true;
        }

        // Check app blacklist
        if (blockedApps.contains(appType)) {
            return true;
        }

        // Check domain blacklist (substring match)
        if (sni != null && !sni.isEmpty()) {
            String lowerSni = sni.toLowerCase();
            for (String domain : blockedDomains) {
                if (lowerSni.contains(domain)) {
                    return true;
                }
            }
        }

        return false;
    }

    public int getBlockedIPCount() {
        return blockedIps.size();
    }

    public int getBlockedAppCount() {
        return blockedApps.size();
    }

    public int getBlockedDomainCount() {
        return blockedDomains.size();
    }

    public Set<String> getBlockedIpsAsStrings() {
        Set<String> result = new HashSet<>();
        for (int ip : blockedIps) {
            result.add(ipToString(ip));
        }
        return result;
    }

    public Set<AppType> getBlockedApps() {
        return new HashSet<>(blockedApps);
    }

    public Set<String> getBlockedDomains() {
        return new HashSet<>(blockedDomains);
    }

    private static String ipToString(int ip) {
        return ((ip >> 24) & 0xFF) + "." +
               ((ip >> 16) & 0xFF) + "." +
               ((ip >> 8) & 0xFF) + "." +
               (ip & 0xFF);
    }
}
