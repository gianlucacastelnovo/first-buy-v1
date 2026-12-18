package com.crypto.bot.model.tick;

import java.util.ArrayDeque;
import java.util.Deque;

public class TickHistory {


    private final Deque<Tick> data = new ArrayDeque<>();
    private final long windowMs;

    public TickHistory(long windowMs) {
        this.windowMs = windowMs;
    }

    public synchronized void addTick(double price) {
        long now = System.currentTimeMillis();
        data.addLast(new Tick(now, price));
        prune(now);
    }

    public synchronized void addTick(double price, double qty, Boolean buyAggressive) {
        long now = System.currentTimeMillis();
        data.addLast(new Tick(now, price, qty, buyAggressive));
        prune(now);
    }

    private synchronized void prune(long now) {
        long cutoff = now - windowMs;
        while (!data.isEmpty() &&
        		//data.getFirst()!=null &&
        		data.getFirst().ts < cutoff) {
            data.removeFirst();
        }
    }

    public boolean valid() {
        return data.size() >= 2;
    }

    public double trendPct() {
        if (!valid()) return 0.0;
        double first = data.getFirst().price;
        double last = data.getLast().price;
        return (last / first - 1.0) * 100.0;
    }

    public double volatilityPct() {
        if (!valid()) return 0.0;

        double mean = 0.0;
        for (var t : data) mean += t.price;
        mean /= data.size();

        double var = 0.0;
        for (var t : data) {
            double d = t.price - mean;
            var += d * d;
        }
        var /= data.size();

        double stddev = Math.sqrt(var);
        return (stddev / mean) * 100.0;
    }

    public Deque<Tick> view() {
        return data;
    }
}