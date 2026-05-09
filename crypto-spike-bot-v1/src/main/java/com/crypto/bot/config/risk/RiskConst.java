package com.crypto.bot.config.risk;



/**
 * Costanti del modulo rischio.
 * Serve come finestra per calcolare il trend usato per ora nel cal MODE5 RISK -10..+10
 */
public final class RiskConst {

    private RiskConst() {}

    /**
     * Finestra temporale fissa per MODE 5 (RISK_TREND_VOL_1H_v1).
     * 1 ora di memoria per valutare trend + volatilità.
     */
    public static final long RISK_TREND_1H_WINDOW_MS =
            60 * 60 * 1000L; // 1h
}