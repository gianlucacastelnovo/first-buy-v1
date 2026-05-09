package com.crypto.bot;



import com.crypto.bot.ws.BinanceWsBook;

import java.util.Arrays;

public class TestWsBook {

    public static void main(String[] args) throws Exception {

        BinanceWsBook ws = new BinanceWsBook(
                Arrays.asList("BTCUSDT", "ETHUSDT"),
                new BinanceWsBook.Listener() {

                    @Override
                    public void onBook(String symbol, double bid, double ask) {
                        System.out.println(
                                "BOOK " + symbol +
                                " BID=" + bid +
                                " ASK=" + ask
                        );
                    }

                    @Override
                    public void onError(Throwable t) {
                        System.err.println("ERROR:");
                        t.printStackTrace();
                    }

                    @Override
                    public void onInfo(String msg) {
                       // System.out.println("INFO: " + msg);
                    }
                }
        );

        ws.connect();

        // tieni vivo il programma
        Thread.sleep(60_000);

        ws.stop();
        System.out.println("STOP");
    }
}