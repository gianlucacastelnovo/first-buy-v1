package com.crypto.bot.ws;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public class TimeWindowEngine {

    private final Map<String, Deque<TickEntry>> buffers = new HashMap<>();
    private final long windowMillis;

    public TimeWindowEngine(long windowMillis) {
        this.windowMillis = windowMillis;
    }

    public double onTick(String symbol, double price) {

        long now = Instant.now().toEpochMilli();
        var q = buffers.computeIfAbsent(symbol, k -> new ArrayDeque<>());

        q.add(new TickEntry(now, price));

        while (!q.isEmpty() && now - q.peek().ts > windowMillis) {
            q.poll();
        }

        double sum = 0;
        for (var e : q) sum += e.price;

        return sum / q.size();
    }

    private static class TickEntry {
        long ts;
        double price;
        TickEntry(long ts, double price) {
            this.ts = ts;
            this.price = price;
        }
    }
}
