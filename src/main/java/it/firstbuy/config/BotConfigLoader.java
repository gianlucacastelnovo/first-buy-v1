package it.firstbuy.config;

import it.firstbuy.model.TradingMode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BotConfigLoader {

    private static final Path BASE =
            Path.of("C:/work/test/try2buy_v1");

    // =====================================================
    // METODO LEGACY (SINGOLO FILE compra.txt / vendi.txt)
    // =====================================================
    public static BotConfig load(String name) throws Exception {

        Path file = BASE.resolve(name + ".txt");
        Map<String, String> m = loadKeyValueFile(file);

        return buildConfig(m, null);
    }

    // =====================================================
    // 🆕 METODO MULTI-FILE (DOGEUSDC_compra.txt ecc.)
    // =====================================================
    public static BotConfig loadFromFile(
            Path file,
            String symbol) throws Exception {

        Map<String, String> m = loadKeyValueFile(file);
        return buildConfig(m, symbol);
    }

    // =====================================================
    // CORE BUILDER (UNICO PUNTO DI LOGICA)
    // =====================================================
    private static BotConfig buildConfig(
            Map<String, String> m,
            String forcedSymbol) {

        BotConfig c = new BotConfig();

        // -------------------------
        // SYMBOL
        // -------------------------
        c.symbol = forcedSymbol != null
                ? forcedSymbol
                : m.get("SYMBOL");

        if (c.symbol == null) {
            throw new RuntimeException("SYMBOL mancante");
        }

        // -------------------------
        // PRICE
        // -------------------------
        c.price = Double.parseDouble(
                m.get("START_PRICE")
        );

        // -------------------------
        // QUANTITY / TOTAL_PRICE
        // -------------------------
        c.quantity = m.containsKey("QUANTITY")
                ? Double.parseDouble(m.get("QUANTITY"))
                : null;

        c.totalPrice = m.containsKey("TOTAL_PRICE")
                ? Double.parseDouble(m.get("TOTAL_PRICE"))
                : null;

        if (c.quantity == null && c.totalPrice == null) {
            throw new RuntimeException(
                    "Devi specificare QUANTITY o TOTAL_PRICE"
            );
        }

        // -------------------------
        // TIMEOUT
        // -------------------------
        long sec = Long.parseLong(
                m.getOrDefault("TIMEOUT_SECONDS", "60")
        );
        c.orderTimeoutMs = sec * 1000;

        // -------------------------
        // TRADING MODE
        // -------------------------
        c.tradingMode = TradingMode.valueOf(
                m.getOrDefault("TRADING_MODE", "SPOT")
        );

        // -------------------------
        // SIM / LIVE
        // -------------------------
        c.simMode = Boolean.parseBoolean(
                m.getOrDefault("SIM_MODE", "false")
        );

        return c;
    }

    // =====================================================
    // RIUSO GENERICO (config + keys)
    // =====================================================
    public static Map<String, String> loadKeyValueFile(Path file) {

        try {
            List<String> lines = Files.readAllLines(file);
            Map<String, String> map = new HashMap<>();

            for (String l : lines) {
                l = l.trim();
                if (l.isEmpty() || l.startsWith("#")) continue;

                String[] p = l.split("=", 2);
                map.put(p[0].trim(), p[1].trim());
            }

            return map;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Errore lettura file: " + file, e
            );
        }
    }
}