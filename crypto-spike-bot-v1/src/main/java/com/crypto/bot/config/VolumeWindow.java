package com.crypto.bot.config;

import java.util.ArrayDeque;
import java.util.Deque;

import com.crypto.bot.ws.TradeEvent;

public class VolumeWindow {

    private final long windowMs;
    private final Deque<TradeEntry> buf = new ArrayDeque<>();

    public VolumeWindow(long windowMs) {
        this.windowMs = windowMs;
    }

    public double onTrade(TradeEvent e) {
        long now = e.ts;
        buf.add(new TradeEntry(now, e.price * e.qty));

        while (!buf.isEmpty() && now - buf.peek().ts > windowMs)
            buf.poll();

        return buf.stream().mapToDouble(t -> t.usd).sum();
    }

    private static class TradeEntry {
        long ts;
        double usd;
        TradeEntry(long ts, double usd) { this.ts = ts; this.usd = usd; }
    }
}
