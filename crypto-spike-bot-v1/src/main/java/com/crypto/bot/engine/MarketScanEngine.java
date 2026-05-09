package com.crypto.bot.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.crypto.bot.model.CryptoSignal;
import com.crypto.bot.model.tick.TickHistory;

public class MarketScanEngine {

    private final Map<String, TickHistory> tickHistory;

    public MarketScanEngine(Map<String, TickHistory> tickHistory) {
        this.tickHistory = tickHistory;
    }

    public List<CryptoSignal> scan() {
        List<CryptoSignal> out = new ArrayList<>();
        for (var e : tickHistory.entrySet()) {
            String sym = e.getKey();
            TickHistory hist = e.getValue();
            if (!hist.valid()) continue;

            double trend = hist.trendPct();
            double vol   = hist.volatilityPct();
            int score = (int)Math.round(trend - vol);

            out.add(new CryptoSignal(sym, trend, vol, score));
        }
        return out;
    }
}