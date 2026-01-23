package com.crypto.bot.engine;

import java.util.List;
import java.util.Map;

import com.crypto.bot.config.TradeRuleEntry;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.TradeClosed;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.report.XlsxWriter;

public class SellEngine {

    private final PortfolioEngine portfolio;
    private final Map<String, Position> openPositions;
    private final Map<String, TradeRuleEntry> rules;
    private final List<TradeClosed> closed;
    private final TelegramReporter telegram;
    private final XlsxWriter xlsx;

    public SellEngine(PortfolioEngine portfolio,
                      Map<String, Position> openPositions,
                      Map<String, TradeRuleEntry> rules,
                      List<TradeClosed> closed,
                      TelegramReporter telegram,
                      XlsxWriter xlsx) {

        this.portfolio = portfolio;
        this.openPositions = openPositions;
        this.rules = rules;
        this.closed = closed;
        this.telegram = telegram;
        this.xlsx = xlsx;
    }

    public boolean trySell(String symbol, double lastPrice) {

        Position p = openPositions.get(symbol);
        if (p == null) return false;

        TradeRuleEntry rule = rules.get(symbol);
        if (rule == null || rule.sell == null) return false;

        double entry = p.entryPrice;
        double delta = (lastPrice - entry) / entry * 100.0;

        if (delta >= rule.sell.take_profit_pct) {
            close(symbol, lastPrice, delta, "TP");
            return true;
        }

        if (delta <= -rule.sell.stop_loss_pct) {
            close(symbol, lastPrice, delta, "SL");
            return true;
        }

        return false;
    }

    private void close(String symbol, double price, double delta, String reason) {
        Position p = openPositions.remove(symbol);
        if (p == null) return;

        long now = System.currentTimeMillis();
        double pnl = (price - p.entryPrice) * p.qty;

        portfolio.onSell(p, price);

        TradeClosed c = new TradeClosed();
        c.symbol = symbol;
        c.entryPrice = p.entryPrice;
        c.exitPrice = price;
        c.qty = p.qty;
        c.pnl = pnl;
        c.timestamp = now;
        c.reason = reason;

        closed.add(c);

        // ---- D1: console
        System.out.printf("[CLOSE] %s %s qty=%.4f entry=%.4f exit=%.4f pnl=%.2f delta=%.2f%%\n",
                reason, symbol, c.qty, c.entryPrice, c.exitPrice, c.pnl, delta);

        // ---- D2: telegram
        if (telegram != null) {
            telegram.sendClose(c, delta);
        }

        // ---- D3: xlsx append
        if (xlsx != null) {
            xlsx.appendClosed(c);
        }
    }
}