package com.crypto.bot.model;

public class ClosedTrade {
    public String symbol;
    public double entryPrice;
    public double exitPrice;
    public double qty;
    public long entryTime;
    public long exitTime;
    public String exitMode;    // TP / SL / ROLL / MANUAL

    public double pnlUSD() {
        return (exitPrice - entryPrice) * qty;
    }

    public double pnlPct() {
        return (exitPrice - entryPrice) / entryPrice * 100.0;
    }
}