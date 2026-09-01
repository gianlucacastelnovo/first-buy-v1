package it.firstbuy.okx;

import it.firstbuy.exchange.ExchangeClient;
import it.firstbuy.model.OrderStatus;
import it.firstbuy.model.TradeOrder;

import java.net.http.HttpClient;

public class OkxClientLive implements ExchangeClient {

    private static final String BASE_URL = "https://www.okx.com";

    private final HttpClient http = HttpClient.newHttpClient();

    private final String apiKey;
    private final String secretKey;
    private final String passphrase;

    public OkxClientLive() {

        OkxCredentials credentials = OkxCredentials.load();

        this.apiKey = credentials.getApiKey();
        this.secretKey = credentials.getSecretKey();
        this.passphrase = credentials.getPassphrase();
    }

    @Override
    public void placeOrder(TradeOrder order) {

        // TODO
    }

    @Override
    public void updateOrderStatus(TradeOrder order) {

        // TODO
    }

    @Override
    public void cancelOrder(TradeOrder order) {

        // TODO
    }

    @Override
    public boolean ping() {

        return true;
    }

    @Override
    public String getName() {

        return "OKX";
    }

    private void pollUntilDone(TradeOrder order)
            throws InterruptedException {

        long start = System.currentTimeMillis();

        while (System.currentTimeMillis() - start
                < order.getTimeoutMillis()) {

            Thread.sleep(2_000);

            updateOrderStatus(order);

            if (order.isFilled() || order.isPartial()) {
                return;
            }
        }

        cancelOrder(order);
    }

}