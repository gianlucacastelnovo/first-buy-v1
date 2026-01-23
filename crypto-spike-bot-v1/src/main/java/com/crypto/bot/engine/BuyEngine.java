package com.crypto.bot.engine;

import java.util.Map;

import com.crypto.bot.config.AllocationConfig;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.util.DateTimeUtil;
import com.crypto.bot.config.TradeRuleEntry;
import com.crypto.bot.config.TradeRules;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;

public class BuyEngine {

    private final PortfolioEngine portfolio;
    private final Map<String, Position> openPositions;
    private final Map<String, TradeRuleEntry> rules;
    private final AllocationConfig alloc;
    private final TelegramReporter telegram;

    private double equitySupplier = 0.0;

    public BuyEngine(PortfolioEngine portfolio,
                     Map<String, Position> openPositions,
                     Map<String, TradeRuleEntry> rules,
                     AllocationConfig alloc,
                     TelegramReporter telegram) {

        this.portfolio = portfolio;
        this.openPositions = openPositions;
        this.rules = rules;
        this.alloc = alloc;
        this.telegram = telegram;
    }

    public void setEquitySupplier(double equity) {
        this.equitySupplier = equity;
    }


    public boolean tryBuy(SpikeEntry se) {

        String symbol = se.symbol;

        if (openPositions.containsKey(symbol)) {
            return false;
        }

        var rule = rules.get(symbol);
        if (rule == null || rule.buy == null) {
        	rule = rules.get("default");
           // return false;
        }

        if (se.spikeCount < rule.buy.spike_count) return false;
        if (se.volUSD < rule.buy.min_vol_usd) return false;
        if (se.pressure < rule.buy.min_pressure) return false;
        if (rule.buy.max_spread_pct > 0 && se.spreadPct > rule.buy.max_spread_pct) return false;

        double price = se.price;
        double equity = equitySupplier;
        double qty = portfolio.computeBuyQty(alloc, price, equity);

        if (qty <= 0) return false;

        long now = System.currentTimeMillis();
        Position p = new Position();
        p.symbol = symbol;
        p.entryPrice = price;
        p.qty = qty;
        p.entryTime = now;

        openPositions.put(symbol, p);
        portfolio.onBuy(p);

        // console debug
        System.out.printf("[BUY] %s qty=%.4f price=%.4f spike=%.2f vol=%.0f"+DateTimeUtil.fmtTsLocal(now)+"\n",
                symbol, qty, price, se.spikeCount, se.volUSD);

        // telegram
        if (telegram != null) {
            telegram.sendBuy(p, se);
        }

        return true;
    }
}