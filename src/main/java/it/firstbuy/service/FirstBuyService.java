package it.firstbuy.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import it.firstbuy.binance.BinanceClient;
import it.firstbuy.config.BotConfig;
import it.firstbuy.exchange.ExchangeClient;
import it.firstbuy.model.Side;
import it.firstbuy.model.TradeOrder;
import it.firstbuy.model.TradePosition;

public class FirstBuyService {

    private final ExchangeClient client;

    public FirstBuyService(ExchangeClient client2) {
        this.client = client2;
    }

    /**
     * Esegue UN SOLO BUY:
     * - LIMIT
     * - timeout gestito dal client
     * - FILLED → apre TradePosition
     * - PARTIALLY_FILLED → CANCEL + FAIL
     * - altro → FAIL
     */
    public TradePosition executeBuy(BotConfig cfg) {

        TradeOrder order = new TradeOrder(
                cfg.symbol,
                Side.BUY,
                cfg.price,
                cfg.tradingMode,
                cfg.orderTimeoutMs,
                cfg.quantity,
                cfg.totalPrice
        );
        order.price=autoCast(order.price);
        System.out.println(
                "🟢 BUY START " +
                order.getSymbol() +
                " @ " +
                order.getPrice() +
                " qty=" +
                order.getQuantity()+
                "MODE=" +
                cfg.tradingMode
        );

        order.price=autoCast(order.price);
        
        // =========================
        // INVIO ORDINE (LIVE o SIM)
        // =========================
        client.placeOrder(order);

        // =========================
        // ESITO
        // =========================

        if (order.isFilled()) {

            TradePosition position = new TradePosition(
                    "POS-" + System.currentTimeMillis(),
                    order.getSymbol(),
                    order.getExecutedQty(),
                    order.getAvgExecutionPrice()
            );

            System.out.println(
                    "✅ BUY FILLED → posizione aperta " +
                    "id=" + position.getPositionId() +
                    " qty=" + position.getEntryQty() +
                    " price=" + position.getEntryPrice()
            );

            return position;
        }

        if (order.isPartial()) {

            System.out.println(
                    "⚠️ BUY PARTIAL (" +
                    order.getExecutedQty() +
                    ") → CANCEL"
            );

            // sicurezza: cancella sempre il residuo
            client.cancelOrder(order);

            return null;
        }

        System.out.println(
                "❌ BUY FALLITO status=" +
                order.getStatus()
        );

        return null;
    }
    


        public static double autoCast(double price) {

            if (price <= 0) {
                throw new IllegalArgumentException("price deve essere > 0");
            }

            BigDecimal bd = BigDecimal.valueOf(price);
            int scale;

            if (price >= 100)                  scale = 2;
            else if (price >= 1)               scale = 2;           
           else if (price >= 0.1)              scale = 3;
           else if (price >= 0.01)             scale = 4;                 
           else if (price >= 0.001)            scale = 5; 
           
           else {
                scale = 9;
            }

            return bd.setScale(scale, RoundingMode.HALF_UP).doubleValue();
        
    }
}