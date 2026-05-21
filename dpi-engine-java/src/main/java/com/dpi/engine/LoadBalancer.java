package com.dpi.engine;
import com.dpi.models.FiveTuple;
import com.dpi.models.Packet;
import java.util.*;

/**
 * Load Balancer thread - distributes packets to Fast Path threads using consistent hashing
 */
public class LoadBalancer extends Thread {
    private final int id;
    private final ThreadSafeQueue<Packet> inputQueue;
    private final List<FastPath> fastPaths;
    private volatile boolean running;
    private long packetsDispatched;

    public LoadBalancer(int id, int numFastPaths) {
        this.id = id;
        this.inputQueue = new ThreadSafeQueue<>(1024);
        this.fastPaths = new ArrayList<>();
        this.running = true;
        this.packetsDispatched = 0;
        setName("LoadBalancer-" + id);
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

                // Hash to select FastPath (consistent hashing)
                int fpIndex = (hashTuple(packet.getTuple()) & Integer.MAX_VALUE) % fastPaths.size();
                fastPaths.get(fpIndex).getInputQueue().push(packet);
                packetsDispatched++;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /**
     * Hash the five-tuple for consistent hashing
     */
    private int hashTuple(FiveTuple tuple) {
        return Objects.hash(tuple.getSrcIp(), tuple.getDstIp(),
                tuple.getSrcPort(), tuple.getDstPort(), tuple.getProtocol());
    }

    public ThreadSafeQueue<Packet> getInputQueue() {
        return inputQueue;
    }

    public void addFastPath(FastPath fp) {
        fastPaths.add(fp);
    }

    public void shutdown() {
        running = false;
    }

    public long getPacketsDispatched() {
        return packetsDispatched;
    }
}
