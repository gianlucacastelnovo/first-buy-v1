package it.firstbuy.binance;

import it.firstbuy.model.TradeOrder;

public interface BinanceClient {

    /**
     * Invia un ordine a Binance (o SIM).
     *
     * Responsabilità del client:
     * - invio ordine
     * - polling stato
     * - gestione timeout
     * - aggiornamento TradeOrder via updateFromBinance
     */
    void placeOrder(TradeOrder order);

    /**
     * Cancella un ordine aperto.
     * Usato in caso di PARTIAL FILL o timeout.
     */
    void cancelOrder(TradeOrder order);

	void updateOrderStatus(TradeOrder order);
}