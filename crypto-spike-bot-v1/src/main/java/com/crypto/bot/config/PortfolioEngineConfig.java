package com.crypto.bot.config;

public class PortfolioEngineConfig {

    private final PortfolioConfig cfg;
    private double cash;

    public PortfolioEngineConfig(PortfolioConfig cfg) {
        this.cfg = cfg;
        this.cash = cfg.initial_cash_usd;
    }

    public double computeBuyQty(double price, double equity) {

        switch (cfg.allocation.mode) {

            case "fixed":
                double usd = cfg.allocation.fixed_usd;
                return usd / price;

            case "unit":
                return cfg.allocation.fixed_unit;

            case "pct":
            default:
                double pct = cfg.allocation.pct / 100.0;
                double allocUsd = equity * pct;
                return allocUsd / price;
        }
    }
}
