package com.crypto.bot.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Recupera da OKX il volume cumulativo della candela giornaliera corrente.
 * Viene usato come fotografia ogni 30 minuti.
 *
 * Per le coppie spot viene preferito volCcyQuote, cioe' il volume in valuta quote
 * (tipicamente USDT). Se non disponibile, fa fallback a volCcy e poi vol.
 */
public class OkxDailyVolumeClient {

    private static final String BASE_URL = "https://eea.okx.com";

    private final HttpClient http;
    private final ObjectMapper mapper;

    public OkxDailyVolumeClient() {
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.mapper = new ObjectMapper();
    }

    public Map<String, Double> getDailyVolumes(Iterable<String> cryptos) {
        Map<String, Double> result = new LinkedHashMap<>();

        for (String crypto : cryptos) {
            try {
                Double volume = getDailyVolume(crypto);
                if (volume != null) {
                    result.put(crypto, volume);
                }
            } catch (Exception e) {
                System.err.println("OKX volume " + crypto + ": " + e.getMessage());
            }
        }

        return result;
    }

    public Double getDailyVolume(String crypto) throws Exception {
        String instId = toOkxSpotSymbol(crypto);

        String path = "/api/v5/market/candles"
                + "?instId=" + urlEncode(instId)
                + "&bar=1D"
                + "&limit=1";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = http.send(
                request,
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode root = mapper.readTree(response.body());

        if (!"0".equals(root.path("code").asText())) {
            throw new IllegalStateException(
                    "OKX code=" + root.path("code").asText()
                            + " msg=" + root.path("msg").asText());
        }

        JsonNode data = root.path("data");
        if (!data.isArray() || data.isEmpty()) {
            return null;
        }

        JsonNode candle = data.get(0);

        // OKX candle:
        // 0 ts, 1 o, 2 h, 3 l, 4 c, 5 vol, 6 volCcy, 7 volCcyQuote, 8 confirm
        String value = candle.size() > 7 ? candle.get(7).asText() : "";
        if (value == null || value.isBlank() || "0".equals(value)) {
            value = candle.size() > 6 ? candle.get(6).asText() : "";
        }
        if (value == null || value.isBlank()) {
            value = candle.size() > 5 ? candle.get(5).asText() : "";
        }

        if (value == null || value.isBlank()) {
            return null;
        }

        return new BigDecimal(value).doubleValue();
    }

    private static String toOkxSpotSymbol(String crypto) {
        String s = crypto.trim().toUpperCase();

        if (s.contains("-")) {
            return s;
        }

        // Se arriva BTCUSDT/ONDOUSDT, normalizza in BTC-USDT/ONDO-USDT.
        if (s.endsWith("USDT")) {
            return s.substring(0, s.length() - 4) + "-USDT";
        }
        if (s.endsWith("USDC")) {
            return s.substring(0, s.length() - 4) + "-USDC";
        }

        return s + "-USDT";
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
