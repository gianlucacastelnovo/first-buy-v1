package com.crypto.bot.config;

public class TradeRules {
    public Buy buy;
    public Sell sell;

    public static class Buy {
        public int spike_count;
        public double min_vol_usd;
        public int min_pressure;
        public double max_spread_pct;
    }

    public static class Sell {
        public double stop_loss_pct;
        public double take_profit_pct;
    }
}
