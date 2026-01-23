package com.crypto.bot.engine;

import com.crypto.bot.config.AllocationConfig;
import com.crypto.bot.model.Position;

public class PortfolioEngine {

    public double cash;

    public PortfolioEngine(double initial) {
        this.cash = initial;
    }

    public double computeBuyQty(AllocationConfig a, double price, double equity) {

        switch (a.mode) {

            case "pct":
                double usd = equity * (a.pct / 100.0);
                return usd / price;

            case "fixed":
                return a.fixed_usd / price;

            case "unit":
                return a.fixed_unit;

            default:
                throw new RuntimeException("Unknown allocation mode: " + a.mode);
        }
    }

    public void onBuy(Position p) {
        double used = p.qty * p.entryPrice;
        cash -= used;
    }

    public void onSell(Position p, double price) {
        double ret = p.qty * price;
        cash += ret;
    }
}
