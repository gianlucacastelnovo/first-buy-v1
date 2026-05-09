package it.firstbuy;

import it.firstbuy.binance.*;
import it.firstbuy.config.*;
import it.firstbuy.model.TradePosition;
import it.firstbuy.service.*;
import it.firstbuy.util.*;

import java.nio.file.Path;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
public class Main {

    private static final long LOOP_MS = 30_000;

    public static void main(String[] args) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.ipify.org"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("IP pubblico: " + response.body());
        System.out.println("🤖 TRY2BUY V1 STARTED (multi-file, multi-crypto)");

        while (true) {
            try {
                processBuyFiles();
                processSellFiles();
                Thread.sleep(LOOP_MS);
            } catch (Exception e) {
                e.printStackTrace();
                try {
                    Thread.sleep(LOOP_MS);
                } catch (InterruptedException ignored) {}
            }
        }
    }

    // =====================================================
    // BUY FILES
    // =====================================================
    private static void processBuyFiles() throws Exception {

        for (Path file : FileCommandUtil.findBuyFiles()) {

            if (!FileLockUtil.tryLock(file)) {
                continue;
            }

            boolean success = false;
            BotConfig cfg = null;

            try {
                String symbol =
                        FileCommandUtil.extractSymbol(file);

                System.out.println("📄 BUY FILE → " + file.getFileName());

                cfg = BotConfigLoader.loadFromFile(file, symbol);

                BinanceClient client =
                        cfg.simMode
                                ? new BinanceClientSim()
                                : new BinanceClientLive();

                FirstBuyService service =
                        new FirstBuyService(client);

                TradePosition position =
                        service.executeBuy(cfg);

                success = (position != null);

                if (success) {
                    System.out.println(
                            "✅ BUY OK → positionId=" +
                            position.getPositionId()
                    );
                } else {
                    System.out.println("❌ BUY FAIL → " + symbol);
                }

            } finally {

                if (cfg != null) {
                    FileCommandUtil.archive(
                            file,
                            cfg.symbol,
                            cfg.symbol,
                            success
                    );
                }

                FileLockUtil.unlock(file);
            }
        }
    }

    // =====================================================
    // SELL FILES
    // =====================================================
    private static void processSellFiles() throws Exception {

        for (Path file : FileCommandUtil.findSellFiles()) {

            if (!FileLockUtil.tryLock(file)) {
                continue;
            }

            boolean success = false;
            BotConfig cfg = null;

            try {
                String symbol =
                        FileCommandUtil.extractSymbol(file);

                System.out.println("📄 SELL FILE → " + file.getFileName());

                cfg = BotConfigLoader.loadFromFile(file, symbol);

                BinanceClient client =
                        cfg.simMode
                                ? new BinanceClientSim()
                                : new BinanceClientLive();

                SellService service =
                        new SellService(client);

                success = service.executeSell(cfg);

                if (success) {
                    System.out.println("✅ SELL OK → " + symbol);
                } else {
                    System.out.println("❌ SELL FAIL → " + symbol);
                }

            } finally {

                if (cfg != null) {
                    FileCommandUtil.archive(
                            file,
                            cfg.symbol,
                            "vendi",
                            success
                    );
                }

                FileLockUtil.unlock(file);
            }
        }
    }
}