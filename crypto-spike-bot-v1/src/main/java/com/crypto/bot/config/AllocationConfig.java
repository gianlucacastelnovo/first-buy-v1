package com.crypto.bot.config;

public class AllocationConfig {

    // "pct" | "fixed" | "unit"
    public String mode;

    // mode = pct
    public double pct;         // es: 5 => 5% del portafoglio

    // mode = fixed
    public double fixed_usd;   // es: 50 USDC per trade

    // mode = unit
    public double fixed_unit;  // es: 0.01 BTC per trade

    @Override
    public String toString() {
        return "AllocationConfig{" +
                "mode='" + mode + '\'' +
                ", pct=" + pct +
                ", fixed_usd=" + fixed_usd +
                ", fixed_unit=" + fixed_unit +
                '}';
    }
}
