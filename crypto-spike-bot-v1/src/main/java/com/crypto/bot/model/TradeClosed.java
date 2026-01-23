package com.crypto.bot.model;

import java.util.Date;

public class TradeClosed {
    public String symbol;
    public double entryPrice;
    public double exitPrice;
    public double qty;
    public double pnl;
    public long timestamp;
    public String reason; // "TP" | "SL"
	public Date entryTime;
	public Date exitTime;
}