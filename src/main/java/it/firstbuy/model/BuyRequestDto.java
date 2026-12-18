package it.firstbuy.model;

import java.math.BigDecimal;

public record BuyRequestDto(
        String crypto,
        String symbol,
        OrderSide side,
        OrderAction action,
        BuyMode mode,
        BigDecimal amountUsdc,
        BigDecimal leverage,
        BigDecimal tpPct,
        BigDecimal slPct,
        BigDecimal tpAss,
        BigDecimal slAss,
        BigDecimal tpUsd,
        BigDecimal slUsd,
        BigDecimal price,
        String clientOrderId
) {
}