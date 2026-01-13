package com.crypto.bot.ws;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import com.crypto.bot.util.MiniJson;

public class BinanceWS {

    private final List<String> symbols;
    private final BiConsumer<String,Double> priceHandler;
    private final BookHandler bookHandler;
    private final int reconnectDelaySec;

    private WebSocketClient client;
    private final AtomicBoolean connected = new AtomicBoolean(false);

    public interface BookHandler {
        void onBook(String symbol,
                    double bid,
                    double bidVol,
                    double ask,
                    double askVol);
    }

    public BinanceWS(List<String> symbols,
                     BiConsumer<String, Double> priceHandler,
                     BookHandler bookHandler,
                     int reconnectDelaySec) {
        this.symbols = symbols;
        this.priceHandler = priceHandler;
        this.bookHandler = bookHandler;
        this.reconnectDelaySec = reconnectDelaySec;
    }

    public void start() {
        try {
            String streams = symbols.stream()
                    .map(s -> s.toLowerCase() + "@ticker/" + s.toLowerCase() + "@bookTicker")
                    .reduce((a,b)->a+"/"+b).orElse("");

            URI uri = new URI("wss://stream.binance.com:9443/stream?streams=" + streams);

            client = new WebSocketClient(uri) {

                @Override
                public void onOpen(ServerHandshake handshake) {
                    connected.set(true);
                    System.out.println("[WS] CONNECTED");
                }

                @Override
                public void onMessage(String msg) {
                    parse(msg);
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    connected.set(false);
                    System.out.println("[WS] CLOSED: " + reason);
                    reconnect();
                }

                @Override
                public void onError(Exception ex) {
                    System.err.println("[WS] ERROR: " + ex.getMessage());
                }
            };

            client.connect();

        } catch (Exception e) {
            System.err.println("[WS] START FAIL: " + e.getMessage());
            reconnect();
        }
    }

    private void parse(String raw) {
        // multi-stream wrapper
        if (raw.contains("\"data\"")) {
            int i = raw.indexOf("\"data\":");
            if (i < 0) return;
            raw = raw.substring(i + 7).trim();
            if (raw.endsWith("}")) raw = raw.substring(0, raw.length()-1);
            if (raw.endsWith("}")) raw = raw.substring(0, raw.length()-1);
        }

        MiniJson js = MiniJson.parse(raw);

        // ticker: has "c" and "s"
        if (raw.contains("\"c\"") && raw.contains("\"s\"")) {
            String s = js.getStr("s");
            Double c = js.getDouble("c");
            if (s != null && c != null) {
                priceHandler.accept(s.toUpperCase(), c);
            }
            return;
        }

        // bookTicker: has "b","B","a","A"
        if (raw.contains("\"b\"") && raw.contains("\"a\"") &&
            raw.contains("\"B\"") && raw.contains("\"A\"")) {

            String s = js.getStr("s");
            Double b = js.getDouble("b");
            Double B = js.getDouble("B");
            Double a = js.getDouble("a");
            Double A = js.getDouble("A");

            if (s != null && b != null && a != null) {
                double bidVol = (B != null ? B : 0);
                double askVol = (A != null ? A : 0);
                bookHandler.onBook(s.toUpperCase(), b, bidVol, a, askVol);
            }
        }
    }

    private void reconnect() {
        try {
            Thread.sleep(reconnectDelaySec * 1000L);
        } catch (InterruptedException ignored){}
        start();
    }

    public void close() {
        try {
            if (client != null && connected.get()) client.close();
        } catch(Exception ignore){}
    }
}
