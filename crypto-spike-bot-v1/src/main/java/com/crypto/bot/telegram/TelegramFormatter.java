package com.crypto.bot.telegram;

public class TelegramFormatter {

    public static String fmtUSD(double v) {
        return String.format("%.0f$", v);
    }

    public static String fmtUSDi(double v) {
        return String.format("%.0f$", v);
    }

    public static String fmtUSD2(double v) {
        return String.format("%.2f$", v);
    }

    public static String fmtPct(double v) {
        return String.format("%+.1f%%", v);
    }

    public static String fmtDeltaUSD(double v) {
        return String.format("%+.0f$", v);
    }

    public static String fmtDeltaPct(double v) {
        return String.format("%+.1f%%", v);
    }
}
