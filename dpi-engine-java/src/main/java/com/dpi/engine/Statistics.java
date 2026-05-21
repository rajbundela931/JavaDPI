package com.dpi.engine;

import com.dpi.models.AppType;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * Thread-safe statistics tracking for DPI engine
 */
public class Statistics {
    private final AtomicLong totalPackets = new AtomicLong(0);
    private final AtomicLong totalBytes = new AtomicLong(0);
    private final AtomicLong tcpPackets = new AtomicLong(0);
    private final AtomicLong udpPackets = new AtomicLong(0);
    private final AtomicLong forwarded = new AtomicLong(0);
    private final AtomicLong dropped = new AtomicLong(0);

    private final ConcurrentHashMap<AppType, AtomicLong> appStats = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AppType> sniMap = new ConcurrentHashMap<>();

    public void recordPacket(long bytes, byte protocol, AppType appType) {
        totalPackets.incrementAndGet();
        totalBytes.addAndGet(bytes);

        if (protocol == 6) {  // TCP
            tcpPackets.incrementAndGet();
        } else if (protocol == 17) {  // UDP
            udpPackets.incrementAndGet();
        }

        appStats.computeIfAbsent(appType, k -> new AtomicLong(0)).incrementAndGet();
    }

    public void recordForwarded() {
        forwarded.incrementAndGet();
    }

    public void recordDropped() {
        dropped.incrementAndGet();
    }

    public void recordSNI(String sni, AppType appType) {
        sniMap.putIfAbsent(sni, appType);
    }

    // Getters
    public long getTotalPackets() {
        return totalPackets.get();
    }

    public long getTotalBytes() {
        return totalBytes.get();
    }

    public long getTcpPackets() {
        return tcpPackets.get();
    }

    public long getUdpPackets() {
        return udpPackets.get();
    }

    public long getForwarded() {
        return forwarded.get();
    }

    public long getDropped() {
        return dropped.get();
    }

    public Map<AppType, Long> getAppStats() {
        Map<AppType, Long> result = new HashMap<>();
        for (Map.Entry<AppType, AtomicLong> entry : appStats.entrySet()) {
            result.put(entry.getKey(), entry.getValue().get());
        }
        return result;
    }

    public Map<String, AppType> getSniMap() {
        return new HashMap<>(sniMap);
    }

    public int getUniqueFlows() {
        return sniMap.size();
    }

    public void reset() {
        totalPackets.set(0);
        totalBytes.set(0);
        tcpPackets.set(0);
        udpPackets.set(0);
        forwarded.set(0);
        dropped.set(0);
        appStats.clear();
        sniMap.clear();
    }
}
