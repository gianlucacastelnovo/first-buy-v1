package it.firstbuy.binance;

import it.firstbuy.config.BotConfigLoader;
import it.firstbuy.exchange.ExchangeClient;
import it.firstbuy.model.*;
import it.firstbuy.util.TradeMathUtil;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Map;

public class BinanceClientLive implements ExchangeClient {

    private static final String BASE_URL =
            "https://api.binance.com";

    private final HttpClient http =
            HttpClient.newHttpClient();

    private String apiKey =
            System.getenv("BINANCE_API_KEY");

    private String secretKey =
            System.getenv("BINANCE_SECRET_KEY");
    public BinanceClientLive() {

        Map<String,String> keys =
                BotConfigLoader.loadKeyValueFile(
                    Path.of("C:/work/test/try2buy_v1/binance.keys")
                );

        this.apiKey = keys.get("API_KEY");
        this.secretKey = keys.get("SECRET_KEY");

        if (apiKey == null || secretKey == null) {
            throw new IllegalStateException(
                "API_KEY o SECRET_KEY mancanti in binance.keys"
            );}
        }
    // =====================================================
    // PLACE ORDER (LIMIT)
    // =====================================================
    @Override
    public void placeOrder(TradeOrder order) {

        try {
            long ts = Instant.now().toEpochMilli();

            String baseQuery =
                    "symbol=" + order.getSymbol() +
                    "&side=" + order.getSide() +
                    "&type=LIMIT" +
                    "&timeInForce=GTC" +
                    "&quantity=" + TradeMathUtil.format(order.getQuantity()) +
                    "&price=" + TradeMathUtil.format(order.getPrice()) +
                    "&timestamp=" + ts;

            String endpoint;
            String query;

            // =========================
            // SPOT vs MARGIN CROSS
            // =========================
            if (order.getTradingMode() == TradingMode.MARGIN_CROSS) {

                endpoint = "/sapi/v1/margin/order";

                query = baseQuery +
                        "&isIsolated=false"; // CROSS

            } else {
                // SPOT (default)

                endpoint = "/api/v3/order";
                query = baseQuery;
            }

            String signed = sign(query);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(
                            BASE_URL +
                            endpoint +
                            "?" + query +
                            "&signature=" + signed))
                    .header("X-MBX-APIKEY", apiKey)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> res =
                    http.send(req, HttpResponse.BodyHandlers.ofString());

            if (res.statusCode() != 200) {
                throw new RuntimeException(res.body());
            }

            // -------------------------
            // PARSE orderId
            // -------------------------
            String body = res.body();
            String orderId = body.replaceAll(
                    ".*\"orderId\":(\\d+).*", "$1");

            order.updateFromBinance(
                    orderId,
                    OrderStatus.NEW,
                    0,
                    0,
                    System.currentTimeMillis()
            );

            pollUntilDone(order);

        } catch (Exception e) {
            throw new RuntimeException("Errore placeOrder", e);
        }
    }
    @Override
    public void updateOrderStatus(TradeOrder order) {

        try {
            long ts = Instant.now().toEpochMilli();

            String baseQuery =
                    "symbol=" + order.getSymbol() +
                    "&orderId=" + order.getOrderId() +
                    "&timestamp=" + ts;

            String endpoint;
            String query;

            // =========================
            // SPOT vs MARGIN CROSS
            // =========================
            if (order.getTradingMode() == TradingMode.MARGIN_CROSS) {

                endpoint = "/sapi/v1/margin/order";
                query = baseQuery; // isIsolated NON serve qui

            } else {
                // SPOT
                endpoint = "/api/v3/order";
                query = baseQuery;
            }

            String signed = sign(query);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(
                            BASE_URL +
                            endpoint +
                            "?" + query +
                            "&signature=" + signed))
                    .header("X-MBX-APIKEY", apiKey)
                    .GET()
                    .build();

            HttpResponse<String> res =
                    http.send(req, HttpResponse.BodyHandlers.ofString());

            if (res.statusCode() != 200) {
                throw new RuntimeException(res.body());
            }

            // -------------------------
            // PARSE RESPONSE
            // -------------------------
            String body = res.body();

            OrderStatus status = OrderStatus.valueOf(
                    body.replaceAll(
                            ".*\"status\":\"(\\w+)\".*", "$1"
                    )
            );

            double executedQty = Double.parseDouble(
                    body.replaceAll(
                            ".*\"executedQty\":\"([0-9.]+)\".*", "$1"
                    )
            );

            double avgPrice =
                    executedQty > 0
                            ? Double.parseDouble(
                                body.replaceAll(
                                    ".*\"cummulativeQuoteQty\":\"([0-9.]+)\".*", "$1"
                                )
                            ) / executedQty
                            : 0;

            order.updateFromBinance(
                    order.getOrderId(),
                    status,
                    executedQty,
                    avgPrice,
                    System.currentTimeMillis()
            );

        } catch (Exception e) {
            throw new RuntimeException("Errore updateOrderStatus", e);
        }
    }
    @Override
    public void cancelOrder(TradeOrder order) {

        try {
            long ts = Instant.now().toEpochMilli();

            String baseQuery =
                    "symbol=" + order.getSymbol() +
                    "&orderId=" + order.getOrderId() +
                    "&timestamp=" + ts;

            String endpoint;
            String query;

            // =========================
            // SPOT vs MARGIN CROSS
            // =========================
            if (order.getTradingMode() == TradingMode.MARGIN_CROSS) {

                endpoint = "/sapi/v1/margin/order";
                query = baseQuery; // isIsolated=false NON serve nel cancel

            } else {
                // SPOT
                endpoint = "/api/v3/order";
                query = baseQuery;
            }

            String signed = sign(query);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(
                            BASE_URL +
                            endpoint +
                            "?" + query +
                            "&signature=" + signed))
                    .header("X-MBX-APIKEY", apiKey)
                    .DELETE()
                    .build();

            HttpResponse<String> res =
                    http.send(req, HttpResponse.BodyHandlers.ofString());

            if (res.statusCode() != 200) {
                throw new RuntimeException(res.body());
            }

            // Binance risponde con lo stato finale
            order.updateFromBinance(
                    order.getOrderId(),
                    OrderStatus.CANCELED,
                    order.getExecutedQty(),
                    order.getAvgExecutionPrice(),
                    System.currentTimeMillis()
            );

        } catch (Exception e) {
            throw new RuntimeException("Errore cancelOrder", e);
        }
    }
    // =====================================================
    // POLLING
    // =====================================================
    private void pollUntilDone(TradeOrder order)
            throws InterruptedException {

        long start = System.currentTimeMillis();

        while (System.currentTimeMillis() - start <
                order.getTimeoutMillis()) {

            Thread.sleep(2_000);

            updateOrderStatus(order);

            if (order.isFilled() || order.isPartial()) {
                return;
            }
        }

        cancelOrder(order);
    }

    // =====================================================
    // SIGNATURE
    // =====================================================
    private String sign(String data) throws Exception {

        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(
                secretKey.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"));

        byte[] raw = mac.doFinal(
                data.getBytes(StandardCharsets.UTF_8));

        return bytesToHex(raw);
    }

    private String bytesToHex(byte[] bytes) {

        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}