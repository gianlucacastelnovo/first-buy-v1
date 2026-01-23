package com.crypto.bot.engine;

import com.crypto.bot.model.Position;
import java.util.Map;

public class PnLEngine {

    public static double deltaUSD(Position p, double lastPrice) {
        return (lastPrice - p.entryPrice) * p.qty;
    }

    public static double deltaPct(Position p, double lastPrice) {
        return (lastPrice - p.entryPrice) / p.entryPrice * 100.0;
    }
}