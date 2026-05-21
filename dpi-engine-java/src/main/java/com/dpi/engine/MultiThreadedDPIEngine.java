package com.dpi.engine;
import com.dpi.parsing.PacketParser;
import com.dpi.io.PcapReader;
import com.dpi.io.PcapWriter;
import com.dpi.models.*;

import java.util.*;
import java.util.concurrent.*;

/**
 * Multi-threaded DPI engine for high-performance packet processing
 */
public class MultiThreadedDPIEngine {
    private final PcapReader reader;
    private final PcapWriter writer;
    private final RuleManager rules;
    private final Statistics stats;
    private final int numLoadBalancers;
    private final int numFastPathsPerLB;
    private final List<LoadBalancer> loadBalancers;
    private final List<FastPath> fastPaths;
    private final ThreadSafeQueue<Packet> outputQueue;
    private Thread readerThread;
    private Thread outputWriterThread;

    public MultiThreadedDPIEngine(int numLoadBalancers, int numFastPathsPerLB) {
        this.reader = new PcapReader();
        this.writer = new PcapWriter();
        this.rules = new RuleManager();
        this.stats = new Statistics();
        this.numLoadBalancers = numLoadBalancers;
        this.numFastPathsPerLB = numFastPathsPerLB;
        this.loadBalancers = new ArrayList<>();
        this.fastPaths = new ArrayList<>();
        this.outputQueue = new ThreadSafeQueue<>(1024);
    }

    /**
     * Initialize threads
     */
    private void initializeThreads() {
        // Create FastPath threads
        for (int i = 0; i < numLoadBalancers * numFastPathsPerLB; i++) {
            FastPath fp = new FastPath(i, rules, stats, outputQueue);
            fastPaths.add(fp);
            fp.start();
        }

        // Create LoadBalancer threads
        for (int i = 0; i < numLoadBalancers; i++) {
            LoadBalancer lb = new LoadBalancer(i, numFastPathsPerLB);

            // Assign FastPaths to this LB
            for (int j = 0; j < numFastPathsPerLB; j++) {
                lb.addFastPath(fastPaths.get(i * numFastPathsPerLB + j));
            }

            loadBalancers.add(lb);
            lb.start();
        }

        System.out.println("✓ Created " + numLoadBalancers + " Load Balancers");
        System.out.println("✓ Created " + fastPaths.size() + " Fast Path threads");
    }

    /**
     * Start output writer thread
     */
    private void startOutputWriter() {
        outputWriterThread = new Thread(() -> {
            try {
                while (true) {
                    Optional<Packet> packetOpt = outputQueue.tryPop(100, TimeUnit.MILLISECONDS);
                    if (packetOpt.isPresent()) {
                        Packet packet = packetOpt.get();
                        writer.writePacket(packet.getTsSec(), packet.getTsUsec(), packet.getData());
                    } else if (Thread.currentThread().isInterrupted()) {
                        break;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "OutputWriter");
        outputWriterThread.start();
    }

    /**
     * Main processing pipeline
     */
    public void processCapture(String inputFile, String outputFile) {
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║       DPI ENGINE v2.0 (Multi-threaded)                     ║");
        System.out.println("╠═══════════════════════════════════════════════════════════╣");
        System.out.println("║ Load Balancers: " + String.format("%2d", numLoadBalancers) +
                "    FPs per LB: " + String.format("%2d", numFastPathsPerLB) +
                "    Total FPs: " + String.format("%2d", fastPaths.size()) + "        ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝");

        // Print rules
        printRules();

        // Open files
        if (!reader.open(inputFile)) {
            System.err.println("Failed to open input file: " + inputFile);
            return;
        }

        if (!writer.open(outputFile)) {
            System.err.println("Failed to open output file: " + outputFile);
            reader.close();
            return;
        }

        // Initialize threads
        initializeThreads();
        startOutputWriter();

        System.out.println("\n[Reader] Processing packets...");

        // Start reader thread
        long startTime = System.currentTimeMillis();
        RawPacket raw = new RawPacket();
        int packetCount = 0;

        while (reader.readNextPacket(raw)) {
            // Parse five-tuple
            ParsedPacket parsed = new ParsedPacket();
            PacketParser.parse(raw, parsed);

            FiveTuple tuple = new FiveTuple(
                    parsed.getSrcIp(),
                    parsed.getDestIp(),
                    parsed.getSrcPort(),
                    parsed.getDestPort(),
                    parsed.getProtocol()
            );

            // Create packet
            Packet packet = new Packet(tuple, raw.getTsSec(), raw.getTsUsec(),
                    raw.getData(), raw.getInclLen(), raw.getOrigLen());

            // Hash to select LoadBalancer
            int lbIndex = (hashTuple(tuple) & Integer.MAX_VALUE) % numLoadBalancers;

            try {
                loadBalancers.get(lbIndex).getInputQueue().push(packet);
                packetCount++;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = (endTime - startTime) / 1000;

        System.out.println("[Reader] Done reading " + packetCount + " packets");

        // Wait for all packets to be processed
        System.out.println("[Engine] Waiting for all packets to be processed...");
        waitForCompletion();

        // Shutdown threads
        shutdown();

        // Close files
        reader.close();
        writer.close();

        // Print report
        printReport(duration);
    }

    /**
     * Wait for all queues to be emptied
     */
    private void waitForCompletion() {
        try {
            Thread.sleep(500);
            while (!allQueuesEmpty()) {
                Thread.sleep(100);
            }
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Check if all queues are empty
     */
    private boolean allQueuesEmpty() {
        for (LoadBalancer lb : loadBalancers) {
            if (!lb.getInputQueue().isEmpty()) return false;
        }
        for (FastPath fp : fastPaths) {
            if (!fp.getInputQueue().isEmpty()) return false;
        }
        return outputQueue.isEmpty();
    }

    /**
     * Shutdown all threads
     */
    private void shutdown() {
        for (LoadBalancer lb : loadBalancers) {
            lb.shutdown();
        }
        for (FastPath fp : fastPaths) {
            fp.shutdown();
        }

        try {
            for (Thread t : new Thread[]{loadBalancers.get(0), fastPaths.get(0)}) {
                if (t != null) t.join(5000);
            }
            outputWriterThread.interrupt();
            outputWriterThread.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Hash the five-tuple
     */
    private int hashTuple(FiveTuple tuple) {
        return Objects.hash(tuple.getSrcIp(), tuple.getDstIp(),
                tuple.getSrcPort(), tuple.getDstPort(), tuple.getProtocol());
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
        System.out.println("║ THREAD STATISTICS                                         ║");

        for (int i = 0; i < loadBalancers.size(); i++) {
            System.out.printf("║   LB%d dispatched:         %-42d║\n", i, loadBalancers.get(i).getPacketsDispatched());
        }

        for (int i = 0; i < fastPaths.size(); i++) {
            System.out.printf("║   FP%d processed:          %-42d║\n", i, fastPaths.get(i).getPacketsProcessed());
        }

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
                    String bar = new String(new char[Math.max(0, bars)]).replace('\0', '?');
                    String status = rules.getBlockedApps().contains(entry.getKey()) ? " (BLOCKED)" : "";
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
            System.err.println("Usage: java MultiThreadedDPIEngine <input.pcap> <output.pcap> [--lbs LBs] [--fps FPs] [--block-ip IP] [--block-app APP] [--block-domain DOMAIN]");
            System.exit(1);
        }

        int numLBs = 2;
        int numFPs = 2;
        String inputFile = args[0];
        String outputFile = args[1];

        // Parse arguments
        for (int i = 2; i < args.length; i += 2) {
            if (i + 1 < args.length) {
                switch (args[i]) {
                    case "--lbs":
                        numLBs = Integer.parseInt(args[i + 1]);
                        break;
                    case "--fps":
                        numFPs = Integer.parseInt(args[i + 1]);
                        break;
                }
            }
        }

        MultiThreadedDPIEngine engine = new MultiThreadedDPIEngine(numLBs, numFPs);

        // Parse blocking rules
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
