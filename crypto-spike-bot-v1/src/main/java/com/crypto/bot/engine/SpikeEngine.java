package com.crypto.bot.engine;

import java.util.ArrayDeque;
import java.util.Deque;

import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.ws.TradeEvent;

public class SpikeEngine {

    private final long windowMs;
    private final double spikeThreshold;
    public SpikeEngine(double spikeThreshold, long windowMs) {
        this.spikeThreshold = spikeThreshold;
        this.windowMs = windowMs;
    }
    private static class Tick {
        double price;
        double qty;
        boolean buyerMaker;
        long ts;
    }

    private final Deque<Tick> window = new ArrayDeque<>();

    private double lastPrice = 0.0;

 

    public SpikeEntry onTrade(TradeEvent te) {

        long now = te.ts;

        Tick t = new Tick();
        t.price = te.price;
        t.qty = te.qty;
        t.buyerMaker = te.buyerMaker;
        t.ts = now;

        window.addLast(t);
        lastPrice = te.price;

        // purge finestra
        long cutoff = now - windowMs;
        while (!window.isEmpty() && window.peekFirst().ts < cutoff) {
            window.removeFirst();
        }

        if (window.size() < 3) {
            return null; // non abbastanza dati
        }

        Tick first = window.peekFirst();
        double p0 = first.price;
        double p1 = lastPrice;
        
     // guardrail per glitch / dati sporchi
        double deltaPct = (p1 - p0) / p0 * 100.0;
        if (deltaPct > 10 || deltaPct < -10 ) {
            return null;
        }
//        if (deltaPct < spikeThreshold) //solo spike no dump
//        	return null;
       

        double vol = 0.0;
        double buyVol = 0.0;
        double sellVol = 0.0;

        // funzione USD per vol
        // nota: assumiamo spot USDC → 1:1
        for (Tick x : window) {
            vol += x.qty * p1;
            if (x.buyerMaker) {
                // buyer maker = aggressor sell
                sellVol += x.qty * p1;
            } else {
                buyVol += x.qty * p1;
            }
        }

        double minVolUsd = 1000; // es. 1500
        double pressure=0;
        double total = buyVol + sellVol;
        if (total < minVolUsd) {
            pressure = 50.0; // neutro
        } else {
            pressure = (buyVol / total) * 100.0;
        }

        SpikeEntry se = new SpikeEntry();
        se.symbol = te.symbol;
        se.timestamp = now;
        se.price = p1;
        se.qty = te.qty;
        se.deltaPct = deltaPct;
        se.volUSD = vol;
        se.pressure = pressure;

        return se;
    }
}