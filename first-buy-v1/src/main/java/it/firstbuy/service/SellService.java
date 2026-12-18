package it.firstbuy.service;

import it.firstbuy.binance.BinanceClient;
import it.firstbuy.config.BotConfig;
import it.firstbuy.exchange.ExchangeClient;
import it.firstbuy.model.*;

public class SellService {

    private final ExchangeClient client;

    public SellService(ExchangeClient client2) {
        this.client = client2;
    }

    /**
     * Esegue UN SOLO SELL:
     * - LIMIT
     * - timeout gestito dal client
     * - FILLED → OK
     * - PARTIALLY_FILLED → CANCEL + FAIL
     * - altro → FAIL
     */
    public boolean executeSell(BotConfig cfg) {

        TradeOrder order = new TradeOrder(
                cfg.symbol,
                Side.SELL,
                cfg.price,
                cfg.tradingMode,
                cfg.orderTimeoutMs,
                cfg.quantity,
                cfg.totalPrice
        );

        System.out.println(
                "🔴 SELL START " +
                order.getSymbol() +
                " @ " +
                order.getPrice() +
                " qty=" +
                order.getQuantity()
        );

        // =========================
        // INVIO ORDINE
        // =========================
        client.placeOrder(order);

        // =========================
        // ESITO
        // =========================

        if (order.isFilled()) {

            System.out.println(
                    "✅ SELL FILLED " +
                    " qty=" +
                    order.getExecutedQty() +
                    " avgPrice=" +
                    order.getAvgExecutionPrice()
            );

            return true;
        }

        if (order.isPartial()) {

            System.out.println(
                    "⚠️ SELL PARTIAL (" +
                    order.getExecutedQty() +
                    ") → CANCEL"
            );

            client.cancelOrder(order);
            return false;
        }

        System.out.println(
                "❌ SELL FALLITO status=" +
                order.getStatus()
        );

        return false;
    }
}