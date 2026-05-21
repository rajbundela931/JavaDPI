package com.dpi.engine;

import com.dpi.models.*;
import com.dpi.parsing.PacketParser;
import com.dpi.parsing.SNIExtractor;

import java.util.*;

/**
 * Fast Path thread - processes packets and performs DPI
 */
public class FastPath extends Thread {
    private final int id;
    private final ThreadSafeQueue<Packet> inputQueue;
    private final ThreadSafeQueue<Packet> outputQueue;
    private final RuleManager rules;
    private final Statistics stats;
    private final Map<FiveTuple, Flow> flows;
    private volatile boolean running;
    private long packetsProcessed;

    public FastPath(int id, RuleManager rules, Statistics stats, ThreadSafeQueue<Packet> outputQueue) {
        this.id = id;
        this.inputQueue = new ThreadSafeQueue<>(1024);
        this.outputQueue = outputQueue;
        this.rules = rules;
        this.stats = stats;
        this.flows = new HashMap<>();
        this.running = true;
        this.packetsProcessed = 0;
        setName("FastPath-" + id);
    }

    @Override
    public void run() {
        while (running) {
            try {
                Optional<Packet> packetOpt = inputQueue.tryPop(100, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (!packetOpt.isPresent()) {
                    continue;
                }

                Packet packet = packetOpt.get();
                processPacket(packet);
                packetsProcessed++;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void processPacket(Packet packet) {
        try {
            // Parse packet
            RawPacket raw = new RawPacket(packet.getTsSec(), packet.getTsUsec(),
                    packet.getLength(), packet.getOriginalLength(), packet.getData());

            ParsedPacket parsed = new ParsedPacket();
            if (!PacketParser.parse(raw, parsed)) {
                return;
            }

            // Get or create flow
            Flow flow = flows.computeIfAbsent(packet.getTuple(), Flow::new);
            flow.incrementPacketCount();
            flow.addByteCount(raw.getInclLen());

            // Extract SNI for HTTPS
            if (parsed.getDestPort() == 443 && parsed.getPayloadLength() > 5) {
                if (SNIExtractor.isTLSClientHello(parsed.getPayload())) {
                    // FIXED: Replaced 'var' with 'Optional<String>'
                    Optional<String> sni = SNIExtractor.extractTLS(parsed.getPayload());
                    if (sni.isPresent()) {
                        String sniValue = sni.get();
                        flow.setSni(sniValue);
                        AppType appType = TypeUtils.sniToAppType(sniValue);
                        flow.setAppType(appType);
                        stats.recordSNI(sniValue, appType);
                    }
                }
            }

            // Extract Host for HTTP
            if (parsed.getDestPort() == 80 && parsed.getPayloadLength() > 5) {
                // FIXED: Replaced 'var' with 'Optional<String>'
                Optional<String> host = SNIExtractor.extractHTTP(parsed.getPayload());
                if (host.isPresent()) {
                    flow.setHttpHost(host.get());
                    if (flow.getAppType() == AppType.UNKNOWN) {
                        flow.setAppType(AppType.HTTP);
                    }
                }
            }

            // Check DNS
            if (parsed.getDestPort() == 53 && parsed.getProtocol() == 17) {
                flow.setAppType(AppType.DNS);
            }

            // Record statistics
            stats.recordPacket(raw.getInclLen(), parsed.getProtocol(), flow.getAppType());

            // Check blocking rules
            if (rules.isBlocked(parsed.getSrcIp(), flow.getAppType(), flow.getSni())) {
                flow.setBlocked(true);
                stats.recordDropped();
            } else {
                // Forward packet to output queue
                outputQueue.push(packet);
                stats.recordForwarded();
            }
        } catch (Exception e) {
            System.err.println("Error processing packet in FastPath-" + id + ": " + e.getMessage());
        }
    }

    public ThreadSafeQueue<Packet> getInputQueue() {
        return inputQueue;
    }

    public void shutdown() {
        running = false;
    }

    public long getPacketsProcessed() {
        return packetsProcessed;
    }
}