package it.firstbuy.exchange;

import it.firstbuy.model.TradeOrder;

public interface ExchangeClient {

    void placeOrder(TradeOrder order);

    void updateOrderStatus(TradeOrder order);

    void cancelOrder(TradeOrder order);

}