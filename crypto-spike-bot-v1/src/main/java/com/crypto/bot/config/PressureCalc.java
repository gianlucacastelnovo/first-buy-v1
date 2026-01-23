package com.crypto.bot.config;
import com.crypto.bot.ws.TradeEvent;

public class PressureCalc {

    private int buys = 0;
    private int sells = 0;

    public double onTrade(TradeEvent e) {
        if (e.buyerMaker) sells++;
        else buys++;
        return buys + sells == 0 ? 50 : (buys * 100.0 / (buys + sells));
    }
}
