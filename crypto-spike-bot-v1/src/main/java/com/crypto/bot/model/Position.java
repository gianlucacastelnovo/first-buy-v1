package com.crypto.bot.model;

public class Position {

    public String symbol;
    public double qty;
    public  double entryPrice;
    public double currentPrice;
	public double exitPrice;
    public long entryTime;


    // runtime mutabile


	public double realizedPnl;

    public Position(String symbol, double qty, double entryPrice, long entryTime) {
        this.symbol = symbol;
        this.qty = qty;
        this.entryPrice = entryPrice;
        this.entryTime = entryTime;
    }

    public Position() {
		this.symbol = "";
		this.qty = 0;
		this.entryPrice = 0;
		this.entryTime = 0;
		
	}

	public void updateCurrentPrice(double price) {
        this.currentPrice = price;
    }

    public double currentPrice() {
        return currentPrice;
    }

    // unrealized PnL in USD
    public double unrealizedPnl() {
        return qty * (currentPrice() - entryPrice);
    }

    // unrealized in %
    public double unrealizedPnlPct() {
        if (entryPrice <= 0) return 0.0;
        return ((currentPrice() - entryPrice) / entryPrice) * 100.0;
    }

    // exposure (value open)
    public double exposureUsd() {
        return qty * currentPrice();
    }

    // time in position (ms)
    public long holdingTimeMs(long now) {
        return now - entryTime;
    }

    @Override
    public String toString() {
        return symbol + " qty=" + qty +
                " entry=" + entryPrice +
                " current=" + currentPrice() +
                " pnl=" + unrealizedPnl() +
                " pnl%=" + unrealizedPnlPct();
    }
}