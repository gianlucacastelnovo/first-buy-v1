package com.crypto.bot.util;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Utility numeriche generiche per output e formattazione.
 * NOTA: questa classe NON deve influenzare la logica finanziaria interna.
 * Usata principalmente per UI (Telegram, console, report, ecc.).
 */
public final class GenericNumberUtil {

    private GenericNumberUtil() {}

    // ThreadLocal perché NumberFormat non è thread-safe
    private static final ThreadLocal<NumberFormat> USD =
        ThreadLocal.withInitial(() -> {
            NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.US);
            nf.setMaximumFractionDigits(2);
            nf.setMinimumFractionDigits(2);
            return nf;
        });

    private static final ThreadLocal<NumberFormat> DECIMAL =
        ThreadLocal.withInitial(() -> {
            NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
            nf.setMaximumFractionDigits(6);
            return nf;
        });

    // =========================================================================
    //  PERCENTUALI
    // =========================================================================

    /**
     * Percent style "report" (senza segno).
     * Esempi:
     *   fmtPct( 3.125 ) -> "3.13%"
     *   fmtPct(-2.556 ) -> "-2.56%"
     */
    public static String fmtPct(double pct) {
        return String.format("%.2f%%", pct);
    }

    /**
     * Percent style "trading" (con segno).
     * Esempi:
     *   fmtDeltaPct( 3.125 ) -> "+3.13%"
     *   fmtDeltaPct(-2.556 ) -> "-2.56%"
     *   fmtDeltaPct( 0.0   ) -> "+0.00%"
     */
    public static String fmtDeltaPct(double pct) {
        return String.format("%+,.2f%%", pct);
    }

    // =========================================================================
    //  USD / CURRENCY
    // =========================================================================

    /**
     * Formatta in USD con due decimali.
     * Esempi:
     *   fmtUsd(1234.5) -> "$1,234.50"
     *   fmtUsd(10)     -> "$10.00"
     */
    public static String fmtUsd(double v) {
        return USD.get().format(v);
    }

    /**
     * Formatta USD con segno (per PnL).
     * Esempi:
     *   fmtDeltaUsd( 125.3) -> "+$125.30"
     *   fmtDeltaUsd(-20.5 ) -> "-$20.50"
     *   fmtDeltaUsd( 0.0  ) -> "+$0.00"
     */
    public static String fmtDeltaUsd(double v) {
        return (v >= 0 ? "+" : "") + fmtUsd(v);
    }

    // =========================================================================
    //  QUANTITA' e DECIMALI
    // =========================================================================

    /**
     * Formatta una quantità generica con massimo 6 decimali.
     * Esempi:
     *   fmtQty(10)        -> "10"
     *   fmtQty(0.123456)  -> "0.123456"
     *   fmtQty(12345.678) -> "12,345.678"
     */
    public static String fmtQty(double v) {
        return DECIMAL.get().format(v);
    }

    /**
     * Formatta decimali con precisione custom.
     * Esempi:
     *   fmtDec(1.2345678, 3) -> "1.235"
     *   fmtDec(1.2345678, 6) -> "1.234568"
     */
    public static String fmtDec(double v, int maxDigits) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(maxDigits);
        return nf.format(v);
    }

    // =========================================================================
    //  CRYPTO PRICE (UI ONLY)
    // =========================================================================

    /**
     * Formatta prezzi crypto con decimali dinamici.
     * Utile per MEME / micro-coin.
     * NON usare per calcoli, SOLO UI.
     *
     * Regole:
     *   >= 1.0       → 2 decimali
     *   >= 0.01      → 4 decimali
     *   >= 0.0001    → 6 decimali
     *   altrimenti   → 10 decimali
     *
     * Esempi:
     *   fmtCryptoPrice(42500.1234)   -> "42500.12"
     *   fmtCryptoPrice(0.123456)     -> "0.1235"
     *   fmtCryptoPrice(0.00083421)   -> "0.000834"
     *   fmtCryptoPrice(0.000000352 ) -> "0.0000003520"
     */
    public static String fmtCryptoPrice(double price) {
        if (price >= 1.0)      return String.format("%.2f", price);
        if (price >= 0.01)     return String.format("%.4f", price);
        if (price >= 0.0001)   return String.format("%.6f", price);
        return String.format("%.10f", price);
    }
}