package it.firstbuy.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BinanceFormatUtil {

    public static String formatByStep(double value, String stepSize) {

        BigDecimal step = new BigDecimal(stepSize);
        int scale = step.stripTrailingZeros().scale();

        return BigDecimal.valueOf(value)
                .setScale(scale, RoundingMode.DOWN)
                .toPlainString();
    }
}