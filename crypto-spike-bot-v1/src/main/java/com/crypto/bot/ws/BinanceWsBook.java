package com.crypto.bot.ws;



import java.util.List;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import okhttp3.*;
import org.json.JSONObject;

import com.crypto.bot.engine.TradeParser;

public class BinanceWsBook {

    private final OkHttpClient http = new OkHttpClient();
    private WebSocket ws;
    private boolean stopped = false;
    private final Map<String, Long> lastEmit = new ConcurrentHashMap<>();
    private final Map<String, Double> lastBid = new ConcurrentHashMap<>();
    private final Map<String, Double> lastAsk = new ConcurrentHashMap<>();

    private final List<String> symbols;
    private final Listener listener;
    private long throttleMs = 10000; // aggiorna max ogni 500 ms
    public interface Listener {
        void onBook(String symbol, double bid, double ask);
        void onError(Throwable t);
        default void onInfo(String msg) {}
    }

    public BinanceWsBook(List<String> symbols, Listener listener) {
        this.symbols = symbols.stream()
                .map(s -> s.replace("-", "").replace("/", "").toUpperCase().concat("USDC"))
                .collect(Collectors.toList());
        this.listener = listener;
    }

    public void connect() {
        if (stopped) return;

        if (symbols.isEmpty()) {
            listener.onInfo("No symbols to subscribe.");
            return;
        }

        String stream = symbols.stream()
                .map(s -> s.toLowerCase() + "@bookTicker")
                .collect(Collectors.joining("/"));

        String url = "wss://stream.binance.com:9443/stream?streams=" + stream;
        listener.onInfo("Connecting WS: " + url);

        Request req = new Request.Builder().url(url).build();

        ws = http.newWebSocket(req, new WebSocketListener() {

            @Override
            public void onMessage(WebSocket socket, String text) {
                try {
                    JSONObject root = new JSONObject(text);
                    JSONObject data = root.getJSONObject("data");

                    String symbol = data.getString("s");
                    double bid = data.getDouble("b");
                    double ask = data.getDouble("a");

                    lastBid.put(symbol, bid);
                    lastAsk.put(symbol, ask);

                    // 🔽 THROTTLE
                    long now = System.currentTimeMillis();
                    long last = lastEmit.getOrDefault(symbol, 0L);

                    if (now - last >= throttleMs) {
                        lastEmit.put(symbol, now);
                        listener.onBook(symbol, bid, ask);
                    }

                } catch (Exception e) {
                    listener.onError(e);
                }
            }

            @Override
            public void onFailure(WebSocket socket, Throwable t, Response r) {
                listener.onError(t);
            }

            @Override
            public void onClosed(WebSocket socket, int code, String reason) {
                listener.onInfo("WS closed " + code + " " + reason);
            }
        });
    }

    public void stop() {
        stopped = true;
        if (ws != null) ws.close(1000, "stop");
    }

    public Double getBid(String symbol) {
        return lastBid.get(symbol.toUpperCase());
    }

    public Double getAsk(String symbol) {
        return lastAsk.get(symbol.toUpperCase());
    }
}