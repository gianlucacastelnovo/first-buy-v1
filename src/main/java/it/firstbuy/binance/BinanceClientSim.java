package it.firstbuy.binance;

import it.firstbuy.exchange.ExchangeClient;
import it.firstbuy.model.*;

public class BinanceClientSim implements ExchangeClient {

    @Override
    public void placeOrder(TradeOrder order) {

        // simulazione invio ordine
        order.updateFromBinance(
                "SIM-" + System.currentTimeMillis(),
                OrderStatus.NEW,
                0,
                0,
                System.currentTimeMillis()
        );

        long start = System.currentTimeMillis();

        // polling fino a timeout
        while (System.currentTimeMillis() - start < order.getTimeoutMillis()) {

            sleep(500);
            updateOrderStatus(order);

            if (order.isFilled() || order.isPartial()) {
                return;
            }
        }

        // timeout
        order.updateFromBinance(
                order.getOrderId(),
                OrderStatus.CANCELED,
                order.getExecutedQty(),
                order.getAvgExecutionPrice(),
                System.currentTimeMillis()
        );
    }

    @Override
    public void cancelOrder(TradeOrder order) {

        order.updateFromBinance(
                order.getOrderId(),
                OrderStatus.CANCELED,
                order.getExecutedQty(),
                order.getAvgExecutionPrice(),
                System.currentTimeMillis()
        );
    }

    @Override
    public void updateOrderStatus(TradeOrder order) {

        // se già concluso → non fare nulla
        if (order.isFilled() || order.isCanceled()) {
            return;
        }

        double r = Math.random();

        // =========================
        // LOGICA DI EVOLUZIONE
        // =========================

        // 20% PARTIAL
        if (r < 0.20 && !order.isPartial()) {

            double partialQty =
                    order.getQuantity() * 0.4;

            order.updateFromBinance(
                    order.getOrderId(),
                    OrderStatus.PARTIALLY_FILLED,
                    partialQty,
                    order.getPrice(),
                    System.currentTimeMillis()
            );
            return;
        }

        // 40% FILLED
        if (r < 0.60) {

            order.updateFromBinance(
                    order.getOrderId(),
                    OrderStatus.FILLED,
                    order.getQuantity(),
                    order.getPrice(),
                    System.currentTimeMillis()
            );
        }

        // altrimenti resta NEW
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}