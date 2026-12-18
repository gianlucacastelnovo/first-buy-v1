package it.firstbuy.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class TradeMathUtil {

    /**
     * Calcola la quantità minima valida per Binance
     * partendo da:
     * - prezzo
     * - minNotional (es. "5")
     * - stepSize (es. "0.0001")
     *
     * Usa SEMPRE truncation (RoundingMode.DOWN).
     */
    public static double calculateMinQuantity(
            double price,
            String minNotional,
            String stepSize) {

        BigDecimal priceBD =
                BigDecimal.valueOf(price);

        BigDecimal minNotionalBD =
                new BigDecimal(minNotional);

        // qty grezza = minNotional / price
        BigDecimal rawQty =
                minNotionalBD.divide(
                        priceBD,
                        16,
                        RoundingMode.DOWN
                );

        return adjustToStep(rawQty.doubleValue(), stepSize);
    }

    /**
     * Aggiusta una quantità allo stepSize Binance
     * tronca SEMPRE verso il basso.
     */
    public static double adjustToStep(
            double quantity,
            String stepSize) {

        BigDecimal qty =
                BigDecimal.valueOf(quantity);

        BigDecimal step =
                new BigDecimal(stepSize);

        // qty / step → floor → * step
        BigDecimal steps =
                qty.divide(
                        step,
                        0,
                        RoundingMode.DOWN
                );

        BigDecimal adjusted =
                steps.multiply(step);

        return adjusted.doubleValue();
    }

    /**
     * Formatta un double in stringa Binance-safe
     * (niente scientific notation).
     */
    public static String format(double value) {
        return BigDecimal.valueOf(value)
                .stripTrailingZeros()
                .toPlainString();
    }
}