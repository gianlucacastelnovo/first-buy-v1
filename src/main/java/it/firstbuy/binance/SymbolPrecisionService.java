package it.firstbuy.binance;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.ConcurrentHashMap;

public class SymbolPrecisionService {

    private static final HttpClient client =
            HttpClient.newHttpClient();

    private static final ConcurrentHashMap<String, String> tickSizeCache =
            new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, String> stepSizeCache =
            new ConcurrentHashMap<>();

    private static final ConcurrentHashMap<String, String> minNotionalCache =
            new ConcurrentHashMap<>();

    // =========================
    // PUBLIC API
    // =========================

    public static String getTickSize(String symbol) {
        return tickSizeCache.computeIfAbsent(
                symbol,
                s -> loadFilterValue(s, "PRICE_FILTER", "tickSize")
        );
    }

    public static String getStepSize(String symbol) {
        return stepSizeCache.computeIfAbsent(
                symbol,
                s -> loadFilterValue(s, "LOT_SIZE", "stepSize")
        );
    }

    /**
     * Binance usa:
     * - NOTIONAL (nuovo)
     * - MIN_NOTIONAL (legacy)
     */
    public static String getMinNotional(String symbol) {
        return minNotionalCache.computeIfAbsent(symbol, s -> {
            String value = loadFilterValueSafe(s, "NOTIONAL", "minNotional");
            if (value != null) {
                return value;
            }
            return loadFilterValue(s, "MIN_NOTIONAL", "minNotional");
        });
    }

    // =========================
    // INTERNAL
    // =========================

    private static String loadFilterValue(
            String symbol,
            String filterType,
            String field) {

        String value = loadFilterValueSafe(symbol, filterType, field);
        if (value == null) {
            throw new RuntimeException(
                "Filtro " + filterType +
                " non trovato per simbolo " + symbol
            );
        }
        return value;
    }

    private static String loadFilterValueSafe(
            String symbol,
            String filterType,
            String field) {

        try {
            String url =
                "https://api.binance.com/api/v3/exchangeInfo?symbol=" +
                symbol;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            String body = response.body();

            String marker = "\"filterType\":\"" + filterType + "\"";
            int idx = body.indexOf(marker);

            if (idx == -1) {
                return null;
            }

            String sub = body.substring(idx);
            String key = "\"" + field + "\":\"";

            int vIdx = sub.indexOf(key);
            if (vIdx == -1) {
                return null;
            }

            return sub.substring(
                    vIdx + key.length(),
                    sub.indexOf("\"", vIdx + key.length())
            );

        } catch (Exception e) {
            throw new RuntimeException(
                "Errore lettura " + filterType +
                " per simbolo " + symbol,
                e
            );
        }
    }
}