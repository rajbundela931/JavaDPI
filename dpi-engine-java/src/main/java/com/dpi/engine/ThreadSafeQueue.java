package com.dpi.engine;

import java.util.*;
import java.util.concurrent.*;

/**
 * Thread-safe blocking queue for inter-thread communication
 */
public class ThreadSafeQueue<T> {
    private final BlockingQueue<T> queue;
    private final int capacity;

    public ThreadSafeQueue(int capacity) {
        this.capacity = capacity;
        this.queue = new LinkedBlockingQueue<>(capacity);
    }

    public ThreadSafeQueue() {
        this(1024);  // Default capacity
    }

    /**
     * Add item to queue (blocking if full)
     */
    public void push(T item) throws InterruptedException {
        queue.put(item);
    }

    /**
     * Remove and return item from queue (blocking if empty)
     */
    public T pop() throws InterruptedException {
        return queue.take();
    }

    /**
     * Try to get item with timeout
     */
    public Optional<T> tryPop(long timeout, TimeUnit unit) throws InterruptedException {
        T item = queue.poll(timeout, unit);
        return Optional.ofNullable(item);
    }

    /**
     * Check if queue is empty
     */
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    /**
     * Get current size
     */
    public int size() {
        return queue.size();
    }

    /**
     * Check capacity
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Drain all elements
     */
    public List<T> drainAll() {
        List<T> list = new ArrayList<>();
        queue.drainTo(list);
        return list;
    }
}
