package com.crypto.bot.ws;


import com.crypto.bot.config.Config;
import com.crypto.bot.engine.TradeParser;
import okhttp3.*;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Bot-ready WS engine:
 *  - USDC first
 *  - fallback USDT
 *  - validate symbols
 *  - multi-stream @trade
 *  - reconnect
 */
public class BinanceWsV1 {

    public interface Listener {
        void onTrade(TradeEvent te);
        void onError(Throwable t);
        default void onReconnect(int attempt) {}
        default void onSymbolsFiltered(List<String> finalSymbols) {}
        default void onInfo(String msg) {}
    }

    private final Listener listener;
    private final List<String> inputSymbols;
    private List<String> finalSymbols;
    private final OkHttpClient http;
    private WebSocket ws;
    private volatile boolean stopped = false;
    private int reconnectAttempt = 0;

    public BinanceWsV1(List<String> symbols, Listener listener) {
        this.listener = listener;
        this.inputSymbols = new ArrayList<>(symbols);

        this.http = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    public void start() {
        this.finalSymbols = normalize(inputSymbols);

        if (finalSymbols.isEmpty()) {
            listener.onError(new RuntimeException("No valid symbols for Binance"));
            return;
        }

        listener.onSymbolsFiltered(finalSymbols);
        connect();
    }

    public void stop() {
        stopped = true;
        if (ws != null) {
            try { ws.close(1000, "stop"); } catch (Exception ignore) {}
        }
        http.dispatcher().executorService().shutdown();
        http.connectionPool().evictAll();
    }

    private void connect() {
        if (stopped) return;

        String streams = finalSymbols.stream()
                .map(s -> s.toLowerCase() + "@trade")
                .collect(Collectors.joining("/"));

        String url = "wss://stream.binance.com:9443/stream?streams=" + streams;

        listener.onInfo("WS connect: " + url);

        Request req = new Request.Builder().url(url).build();

        ws = http.newWebSocket(req, new WebSocketListener() {
            @Override
            public void onMessage(WebSocket socket, String text) {
                TradeEvent te = TradeParser.parse(text);
                if (te != null) listener.onTrade(te);
            }

            @Override
            public void onFailure(WebSocket socket, Throwable t, Response r) {
                listener.onError(t);
                if (!stopped) scheduleReconnect();
            }

            @Override
            public void onClosed(WebSocket socket, int code, String reason) {
                if (!stopped) scheduleReconnect();
            }
        });
    }

    private void scheduleReconnect() {
        reconnectAttempt++;
        listener.onReconnect(reconnectAttempt);

        long delay = Math.min(1000L * reconnectAttempt, 10000L); // up to 10s
        new Timer().schedule(new TimerTask() {
            @Override public void run() { connect(); }
        }, delay);
    }

    // === SYMBOL NORMALIZATION & VALIDATION ===

    private List<String> normalize(List<String> symbols) {
        List<String> result = new ArrayList<>();

        for (String s : symbols) {
            String usdc = s + "USDC";
            String usdt = s + "USDT";

            // per bot v1E: assume Binance ha USDC o USDT
            // fallback USDT se USDC non disponibile:
            if (supports(usdc)) result.add(usdc);
            else if (supports(usdt)) result.add(usdt);
            else listener.onInfo("Symbol skipped: " + s);
        }
        return result;
    }

    private boolean supports(String symbol) {
        // v1E: naive, assume che Binance ce l'abbia
        // v2 (desk): chiamata REST /exchangeInfo
        return true;
    }
}