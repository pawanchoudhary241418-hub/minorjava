package com.udyamsetu.security;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class SlidingWindowRateLimiter {

    private final int maxRequests;
    private final long windowNanos;
    private final int maxClients;
    private final Map<String, Deque<Long>> events = new HashMap<>();

    public SlidingWindowRateLimiter(int maxRequests, double windowSeconds, int maxClients) {
        this.maxRequests = maxRequests;
        this.windowNanos = (long) (windowSeconds * 1_000_000_000L);
        this.maxClients = maxClients;
    }

    public SlidingWindowRateLimiter(int maxRequests) {
        this(maxRequests, 60.0, 4096);
    }

    public synchronized boolean allow(String key) {
        long now = System.nanoTime();
        long cutoff = now - windowNanos;
        Deque<Long> queue = events.computeIfAbsent(key, k -> new ArrayDeque<>());
        while (!queue.isEmpty() && queue.peekFirst() <= cutoff) {
            queue.pollFirst();
        }
        if (queue.size() >= maxRequests) {
            return false;
        }
        queue.addLast(now);
        if (events.size() > maxClients) {
            Iterator<Map.Entry<String, Deque<Long>>> it = events.entrySet().iterator();
            while (it.hasNext()) {
                Deque<Long> q = it.next().getValue();
                if (q.isEmpty() || q.peekLast() <= cutoff) {
                    it.remove();
                }
            }
            while (events.size() > maxClients) {
                String oldestKey = events.entrySet().stream()
                        .min(Comparator.comparingLong(e -> e.getValue().isEmpty() ? 0L : e.getValue().peekLast()))
                        .map(Map.Entry::getKey)
                        .orElse(null);
                if (oldestKey == null) {
                    break;
                }
                events.remove(oldestKey);
            }
        }
        return true;
    }

    public synchronized void reset() {
        events.clear();
    }
}
