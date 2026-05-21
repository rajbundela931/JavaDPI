package com.dpi.engine;

import com.dpi.io.PcapReader;
import com.dpi.io.PcapWriter;
import com.dpi.models.*;
import com.dpi.parsing.PacketParser;
import com.dpi.parsing.SNIExtractor;

import java.util.*;

/**
 * Simple single-threaded DPI engine for learning and testing
 */
public class SimpleDPIEngine {
    private final PcapReader reader;
    private final PcapWriter writer;
    private final RuleManager rules;
    private final Statistics stats;
    private final Map<FiveTuple, Flow> flows;

    public SimpleDPIEngine() {
        this.reader = new PcapReader();
        this.writer = new PcapWriter();
        this.rules = new RuleManager();
        this.stats = new Statistics();
        this.flows = new HashMap<>();
    }

    /**
     * Main processing pipeline
     */
    public void processCapture(String inputFile, String outputFile) {
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║        DPI ENGINE v1.0 (Single-threaded)                  ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝");

        // Print rules
        printRules();

        // Open input file
        if (!reader.open(inputFile)) {
            System.err.println("Failed to open input file: " + inputFile);
            return;
        }

        // Open output file
        if (!writer.open(outputFile)) {
            System.err.println("Failed to open output file: " + outputFile);
            reader.close();
            return;
        }

        System.out.println("\n[Reader] Processing packets...");

        // Process packets
        long startTime = System.currentTimeMillis();
        RawPacket raw = new RawPacket();
        int packetCount = 0;

        while (reader.readNextPacket(raw)) {
            packetCount++;

            // Parse packet
            ParsedPacket parsed = new ParsedPacket();
            if (!PacketParser.parse(raw, parsed)) {
                continue;
            }

            // Create five-tuple
            FiveTuple tuple = new FiveTuple(
                    parsed.getSrcIp(),
                    parsed.getDestIp(),
                    parsed.getSrcPort(),
                    parsed.getDestPort(),
                    parsed.getProtocol()
            );

            // Get or create flow
            Flow flow = flows.computeIfAbsent(tuple, Flow::new);
            flow.incrementPacketCount();
            flow.addByteCount(raw.getInclLen());

            // Extract SNI for HTTPS
            if (parsed.getDestPort() == 443 && parsed.getPayloadLength() > 5) {
                if (SNIExtractor.isTLSClientHello(parsed.getPayload())) {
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
                // Forward packet
                writer.writePacket(raw.getTsSec(), raw.getTsUsec(), raw.getData());
                stats.recordForwarded();
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = (endTime - startTime) / 1000;

        System.out.println("[Reader] Done reading " + packetCount + " packets");

        // Close files
        reader.close();
        writer.close();

        // Print report
        printReport(duration);
    }

    /**
     * Print blocking rules
     */
    private void printRules() {
        if (rules.getBlockedIPCount() > 0) {
            System.out.println("[Rules] Blocked IPs: " + rules.getBlockedIpsAsStrings());
        }
        if (rules.getBlockedAppCount() > 0) {
            for (AppType app : rules.getBlockedApps()) {
                System.out.println("[Rules] Blocked app: " + app);
            }
        }
        if (rules.getBlockedDomainCount() > 0) {
            System.out.println("[Rules] Blocked domains: " + rules.getBlockedDomains());
        }
    }

    /**
     * Print processing report
     */
    private void printReport(long duration) {
        System.out.println("\n╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║                    PROCESSING REPORT                      ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.printf("║ Total Packets:            %-42d║\n", stats.getTotalPackets());
        System.out.printf("║ Total Bytes:              %-42d║\n", stats.getTotalBytes());
        System.out.printf("║ TCP Packets:              %-42d║\n", stats.getTcpPackets());
        System.out.printf("║ UDP Packets:              %-42d║\n", stats.getUdpPackets());
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.printf("║ Forwarded:                %-42d║\n", stats.getForwarded());
        System.out.printf("║ Dropped:                  %-42d║\n", stats.getDropped());
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.printf("║ Duration:                 %-42d seconds║\n", duration);
        System.out.printf("║ Unique Flows:             %-42d║\n", flows.size());
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║                  APPLICATION BREAKDOWN                    ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");

        Map<AppType, Long> appStats = stats.getAppStats();
        long total = stats.getTotalPackets();

        appStats.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(10)
                .forEach(entry -> {
                    long count = entry.getValue();
                    double percent = (100.0 * count) / total;
                    int bars = (int) (percent / 5);
                    
                    String bar = new String(new char[Math.max(0, bars)]).replace('\0', '█');
                    
                    String status = entry.getKey().equals(AppType.UNKNOWN) || entry.getKey().equals(AppType.HTTPS) ? "" :
                                   rules.getBlockedApps().contains(entry.getKey()) ? " (BLOCKED)" : "";
                    System.out.printf("║ %-20s %4d %5.1f%% %s%-11s║\n",
                            entry.getKey(), count, percent, bar, status);
                });

        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║                    DETECTED DOMAINS/SNIs                  ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");

        stats.getSniMap().entrySet().stream()
                .limit(10)
                .forEach(entry -> {
                    System.out.println("║  - " + entry.getKey() + " -> " + entry.getValue());
                });

        System.out.println("╚═══════════════════════════════════════════════════════════╝\n");
    }

    /**
     * Add blocking rule
     */
    public void addBlockingRule(String type, String value) {
        switch (type.toLowerCase()) {
            case "ip":
                rules.blockIP(FiveTuple.stringToIp(value));
                break;
            case "app":
                try {
                    rules.blockApp(AppType.valueOf(value.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    System.err.println("Unknown app type: " + value);
                }
                break;
            case "domain":
                rules.blockDomain(value);
                break;
            default:
                System.err.println("Unknown rule type: " + type);
        }
    }

    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java SimpleDPIEngine <input.pcap> <output.pcap> [--block-ip IP] [--block-app APP] [--block-domain DOMAIN]");
            System.exit(1);
        }

        SimpleDPIEngine engine = new SimpleDPIEngine();

        // Parse command line arguments
        String inputFile = args[0];
        String outputFile = args[1];

        for (int i = 2; i < args.length; i += 2) {
            if (i + 1 < args.length) {
                if (args[i].equals("--block-ip")) {
                    engine.addBlockingRule("ip", args[i + 1]);
                } else if (args[i].equals("--block-app")) {
                    engine.addBlockingRule("app", args[i + 1]);
                } else if (args[i].equals("--block-domain")) {
                    engine.addBlockingRule("domain", args[i + 1]);
                }
            }
        }

        // Process capture
        engine.processCapture(inputFile, outputFile);
    }
}