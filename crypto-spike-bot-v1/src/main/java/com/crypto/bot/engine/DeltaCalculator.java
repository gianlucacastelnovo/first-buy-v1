package com.crypto.bot.engine;

import java.util.Deque;

public class DeltaCalculator {

    // Window-based spike delta (mode A)
    public static double deltaPct(Deque<Double> prices) {
        if (prices.isEmpty()) return 0.0;

        double first = prices.peekFirst();
        double last  = prices.peekLast();

        if (first == 0) return 0.0;

        return (last - first) / first * 100.0;
    }

    public static double deltaUSD(Deque<Double> prices) {
        if (prices.isEmpty()) return 0.0;

        double first = prices.peekFirst();
        double last  = prices.peekLast();

        return last - first;
    }
}
