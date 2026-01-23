package com.crypto.bot.ws;

import java.util.*;

public class WindowEngine {

    private final Map<String, Deque<Double>> buffers = new HashMap<>();
    private final int windowSize;

    public WindowEngine(int windowSize) {
        this.windowSize = windowSize; // es: 20 ticks ~1-2s
    }

    public double onTick(String symbol, double price) {

        var q = buffers.computeIfAbsent(symbol, k -> new ArrayDeque<>());

        q.add(price);

        if (q.size() > windowSize) {
            q.poll();
        }

        return avg(q);
    }

    private double avg(Deque<Double> q) {
        double s = 0;
        for (double v : q) s += v;
        return s / q.size();
    }
}
