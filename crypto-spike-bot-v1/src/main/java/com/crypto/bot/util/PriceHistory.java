package com.crypto.bot.util;

import java.util.LinkedList;

/**
 * Mantiene storico prezzi recenti e calcola % su finestra.
 * Usato da BotEngine per spike/dump multi-window.
 */
public class PriceHistory {

    private static class Node {
        final double price;
        final double timeSec; // epoch seconds

        Node(double p, double t) {
            this.price = p;
            this.timeSec = t;
        }
    }

    // ultimo minuto/pochi minuti tipicamente
    private final LinkedList<Node> data = new LinkedList<>();

    // per filtro cooldown spike/dump
    private Double lastSpikeTimeSec = null;
    private Double lastDumpTimeSec = null;

    public void add(double price) {
        double now = System.currentTimeMillis() / 1000.0;
        data.add(new Node(price, now));
        cleanup(now);
    }

    /**
     * Calcola variazione % rispetto al prezzo di n secondi fa.
     * Se non c'è dato abbastanza vecchio → return null.
     */
    public Double deltaPct(int winSec) {
        if (data.isEmpty()) return null;
        double now = data.getLast().timeSec;
        double target = now - winSec;

        // cerca primo >= target
        Node first = null;
        for (Node n : data) {
            if (n.timeSec >= target) {
                first = n;
                break;
            }
        }
        if (first == null) return null;

        double last = data.getLast().price;
        double prev = first.price;
        if (prev == 0) return null;
        return ((last - prev) / prev) * 100.0;
    }

    /**
     * timestamp ultimo spike
     */
    public Double getLastSpikeTime() {
        return lastSpikeTimeSec;
    }

    public void setLastSpikeTime(double t) {
        this.lastSpikeTimeSec = t;
    }

    /**
     * timestamp ultimo dump
     */
    public Double getLastDumpTime() {
        return lastDumpTimeSec;
    }

    public void setLastDumpTime(double t) {
        this.lastDumpTimeSec = t;
    }

    /**
     * pulisce storico vecchio se più vecchio della max window.
     * tieni 5-10 minuti di dati → sufficiente per windows 10/30/60s
     */
    private void cleanup(double now) {
        double cutoff = now - 300; // 5 min
        while (!data.isEmpty() && data.getFirst().timeSec < cutoff) {
            data.removeFirst();
        }
    }
}
