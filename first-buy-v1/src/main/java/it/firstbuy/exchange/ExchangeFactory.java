package it.firstbuy.exchange;

import it.firstbuy.binance.BinanceClientLive;
import it.firstbuy.binance.BinanceClientSim;
import it.firstbuy.okx.OkxClientLive;
import it.firstbuy.okx.OkxClientSim;

public class ExchangeFactory {

    public static ExchangeClient create(
            ExchangeType type,
            boolean simulation) {

        switch (type) {

            case BINANCE:
                return simulation
                        ? new BinanceClientSim()
                        : new BinanceClientLive();

            case OKX:
                return simulation
                        ? new OkxClientSim()
                        : new OkxClientLive();

            default:
                throw new IllegalArgumentException(
                        "Exchange non supportato");
        }
    }

}