package com.crypto.bot.model;

import com.crypto.bot.engine.Direction;
import com.crypto.bot.engine.MarketClass;

public class SpikeEntry {

    public double deltaUSD;
    public double volUSD;
    public double pressure;
    public double spreadPct;
    public double spikeCount;
	public double qty;
    public String symbol;       // es: "PEPEUSDT"
    public long timestamp;      // epoch millis
    public double price;        // last price sul tick
    public Direction dir;       // BUY spike / SELL dump
    public int trendScore = 0; // 0 = neutro, 10 = fortissimo trend BUY
    // analitica
    public double zScore;       // quanto è "anomalo"
    public double deltaPct;     // % move vs mean/ema

    // facoltativo per simulazione
    public double simPrice;     // entry price se si simula
    public int tickIndex;       // se vuoi referenziare i tick

    // debug class
    public MarketClass marketClass; // MID/MICRO/ULTRA
    public String alert; // null = no alert
    @Override
    public String toString() {
        return "SpikeEntry{" +
                "symbol='" + symbol + '\'' +
                ", ts=" + timestamp +
                ", price=" + price +
                ", dir=" + dir +
                ", z=" + String.format("%.3f", zScore) +
                ", deltaPct=" + String.format("%.2f", deltaPct) +
                ", marketClass=" + marketClass +
                '}';
    }
}
