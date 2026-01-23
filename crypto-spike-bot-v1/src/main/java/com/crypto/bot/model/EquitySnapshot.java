package com.crypto.bot.model;

public class EquitySnapshot {
    public long timestamp;       // epoch
    public double equityUSD;     // cash + unrealized
    public double cashUSD;
    public double unrealizedUSD;
    public double realizedUSD;
    public int openTrades;
    public int closedTrades;
}