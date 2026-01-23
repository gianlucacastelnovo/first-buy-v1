package com.crypto.bot.model;

import java.util.*;

public class Portfolio {

    public double cashUSD;
    public double realizedUSD;

    // open trades keyed by symbol (v1 = no multi-posizione per symbol)
    public Map<String, Position> open = new HashMap<>();

    // closed trades of the day (reset su roll)
    public List<ClosedTrade> closed = new ArrayList<>();
	public long t;
	public double initialCash; 

    public Portfolio(double initialCash) {
        this.cashUSD = initialCash;
    }

    public double unrealizedUSD(Map<String, Double> lastPrices) {
        double v = 0.0;
        for (var e : open.entrySet()) {
            Position p = e.getValue();
            Double lp = lastPrices.get(p.symbol);
            if (lp != null) {
                v += (lp - p.entryPrice) * p.qty;
            }
        }
        return v;
    }

    public double equityUSD(Map<String, Double> lastPrices) {
        return cashUSD + unrealizedUSD(lastPrices) + realizedUSD;
    }
}
