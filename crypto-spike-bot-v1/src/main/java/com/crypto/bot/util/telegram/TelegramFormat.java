package com.crypto.bot.util.telegram;

import com.crypto.bot.util.GenericNumberUtil;
import com.crypto.bot.config.ColorThresholds;

public final class TelegramFormat {

    private TelegramFormat() {}

    /**
     * Colori PnL (dot) secondo la scala definita:
     *
     *  pct <= -0.5      → 🔴 (rosso)
     *  -0.5 < pct < 0   → 🟠 (arancio)
     *  pct = 0          → ⚪ (bianco)
     *  0 < pct <= 0.5   → 🟦 (ciano)
     *  pct > 0.5        → 🟢 (verde)
     */
    public static String pnlDot(double pct) {
        if (pct <= ColorThresholds.RED_MAX)     return "🔴";
        if (pct <  ColorThresholds.ORANGE_MAX)  return "🟠";
        if (pct == 0.0)                         return "⚪";
        if (pct <= ColorThresholds.CYAN_MAX)    return "🟦";
        return "🟢";
    }
    public static String fmtRiskHeat(int riskScore) {
        if (riskScore <= -5) return "🔴";
        if (riskScore < 0)   return "🟠";
        if (riskScore == 0)  return "⚪";
        if (riskScore <= 5)  return "🟦";
        return "🟢";
    }
    /**
     * Formattazione risk score con heat color più valore.
     * Esempio:
     *   riskHeat(4)  → "🟢 +4"
     *   riskHeat(-5) → "🔴 -5"
     *   riskHeat(0)  → "⚪  0"
     */
    public static String fmtRiskScore(int riskScore, String heatColor) {
        return heatColor + " " + String.format("%+d", riskScore);
    }

    /**
     * Timestamp leggibile (UTC o local).
     * Esempio:
     *   fmtTimestamp(1715189345000L) → "15:22:01 UTC"
     */
    public static String fmtTimestamp(long ts) {
        java.time.Instant instant = java.time.Instant.ofEpochMilli(ts);
        java.time.ZonedDateTime zdt = java.time.ZonedDateTime.ofInstant(instant, java.time.ZoneOffset.UTC);
        return zdt.toLocalTime().toString() + " UTC";
    }

    /**
     * Linea per posizioni aperte in Mode-2 (telegram friendly).
     * Formato:
     *   SYMBOL  qty × entry  DOT pnl%  invested → theoretical
     */
    public static String fmtOpenPositionLine(String symbol,
                                             double qty,
                                             double entryPrice,
                                             double currentPrice) {

        double invested = qty * entryPrice;
        double theoretical = qty * currentPrice;
        double pct = (theoretical / invested - 1.0) * 100.0;

        String dot = pnlDot(pct);

        return new StringBuilder()
            .append("• ")
            .append(symbol.toUpperCase())
            .append("  ")
            .append(GenericNumberUtil.fmtQty(qty))
            .append(" × ")
            .append(GenericNumberUtil.fmtCryptoPrice(entryPrice))
            .append("  ")
            .append(dot).append(" ")
            .append(GenericNumberUtil.fmtDeltaPct(pct))
            .append("  ")
            .append(GenericNumberUtil.fmtUsd(invested))
            .append(" → ")
            .append(GenericNumberUtil.fmtUsd(theoretical))
            .toString();
    }
}