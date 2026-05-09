package com.crypto.bot.config;

import java.io.FileInputStream;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import org.yaml.snakeyaml.Yaml;

import com.crypto.bot.spike.VerifySpikeCooldown;

public class ConfigLoader {

    private static final Logger log = Logger.getLogger("ConfigLoader");

    @SuppressWarnings("unchecked")
    public static Config load(InputStream in) throws Exception {

        if (in == null)
            throw new RuntimeException("InputStream null");

        Yaml yaml = new Yaml();
        Map<String, Object> root = yaml.load(in);

        if (root == null)
            throw new RuntimeException("YAML vuoto");

        Config cfg = new Config();
        cfg.simulationId=(String) root.get("simulationId");
        parseSymbols(root, cfg);
        parseThresholds(root, cfg);
        parseWindows(root, cfg);
        parseTiming(root, cfg);
        parseSpikeFilter(root, cfg);
        parseDebug(root, cfg);
        parseTelegram(root, cfg);
        parseTradeRules(root, cfg);
        parsePortfolio(root, cfg);
        
        validateAllocation(cfg.portfolio.allocation);
        parseRoll(root, cfg);
        parseXlsx(root, cfg);

        validateAndFilter(cfg);

        return cfg;
    }
    
    public static Config load(String file) throws Exception {
        try (InputStream in = new FileInputStream(file)) {
            return load(in);
        }
    }

    // ----------------------------------------------------
    // SYMBOLS
    // ----------------------------------------------------
    private static void parseSymbols(Map<String,Object> root, Config cfg) {
        var list = (List<Object>) root.get("symbols");
        if (list == null || list.isEmpty())
            throw new RuntimeException("Missing symbols");

        SymbolsConfig sc = new SymbolsConfig();
        sc.list = new ArrayList<>();
        for (var s : list) sc.list.add(String.valueOf(s));
        cfg.symbols = sc;
    }

    // ----------------------------------------------------
    // THRESHOLDS
    // ----------------------------------------------------
    private static void parseThresholds(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("thresholds"));
        if (map == null)
            throw new RuntimeException("Missing thresholds");

        ThresholdsConfig t = new ThresholdsConfig();
        t.spike = asDouble(map.get("spike"));
        t.dump = asDouble(map.get("dump"));
        cfg.thresholds = t;
    }
    private static long parseMs(String s) {
        s = s.toLowerCase().trim();
        if (s.endsWith("ms")) return Long.parseLong(s.replace("ms",""));
        if (s.endsWith("s")) return Long.parseLong(s.replace("s","")) * 1000L;
        if (s.endsWith("m")) return Long.parseLong(s.replace("m","")) * 60_000L;
        if (s.endsWith("h")) return Long.parseLong(s.replace("h","")) * 3_600_000L;
        throw new RuntimeException("Invalid time: " + s);
    }
    // ----------------------------------------------------
    // WINDOWS (vs YAML: 20s, 30s...)
    // ----------------------------------------------------
    private static void parseWindows(Map<String,Object> root, Config cfg) {
        var list = (List<Object>) root.get("windows");
        if (list == null || list.isEmpty())
            throw new RuntimeException("Missing windows");

        WindowsConfig w = new WindowsConfig();
        w.windows = new ArrayList<>();
        for (var s : list) w.windows.add(String.valueOf(s));

        // pick last for v1E
        String last = w.windows.get(w.windows.size()-1);
        w.tradeWindowMs = parseMs(last);

        cfg.windows = w;
    }

    // ----------------------------------------------------
    // TIMING
    // ----------------------------------------------------
    private static void parseTiming(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("timing"));
        if (map == null)
            throw new RuntimeException("Missing timing");

        TimingConfig t = new TimingConfig();
        t.reconnect_delay = str(map.get("reconnect_delay"));
        cfg.timing = t;
    }

 // ----------------------------------------------------
 // SPIKE_FILTER
 // ----------------------------------------------------
    private static void parseSpikeFilter(Map<String,Object> root, Config cfg) {

        var map = asMap(root.get("spike_filter"));
        if (map == null) return;

        SpikeFilterConfig s = new SpikeFilterConfig();

        // -------------------------
        // DEFAULT RULES
        // -------------------------
        var def = asMap(map.get("default"));
        if (def != null) {
            SpikeFilterEntry e = new SpikeFilterEntry();
            e.cooldown = str(def.get("cooldown"));             // es. "1s"
            e.increment = (int) asInt(def.get("increment"));   // cluster increment
            e.minPressure = asDouble(def.get("min_pressure")); // filtro spike
            e.minVolUsd = asDouble(def.get("min_vol_usd"));    // filtro vol
            e.maxSpreadPct = asDouble(def.get("max_spread_pct"));

            // ---- cooldown mode (default)
            var modeStr = str(def.get("cooldown_mode"));
            if (modeStr != null) {
                e.cooldownMode = VerifySpikeCooldown.Mode.valueOf(modeStr.toUpperCase());
            }

            // ---- delta factor (default)
            e.deltaFactor = asDouble(def.get("delta_factor")); // es. 1.5

            s.defaultRules = e;
        }

        // -------------------------
        // SYMBOL OVERRIDES
        // -------------------------
        var symbols = asMap(map.get("symbols"));
        if (symbols != null) {
            s.symbolOverrides = new HashMap<>();

            for (var entry : symbols.entrySet()) {
                var v = asMap(entry.getValue());
                SpikeFilterEntry se = new SpikeFilterEntry();

                se.cooldown = str(v.get("cooldown"));
                se.increment = (int) asInt(v.get("increment"));
                se.minPressure = asDouble(v.get("min_pressure"));
                se.minVolUsd = asDouble(v.get("min_vol_usd"));
                se.maxSpreadPct = asDouble(v.get("max_spread_pct"));

                // ---- cooldown mode override
                var modeStr = str(v.get("cooldown_mode"));
                if (modeStr != null) {
                    se.cooldownMode = VerifySpikeCooldown.Mode.valueOf(modeStr.toUpperCase());
                }

                // ---- delta factor override
                se.deltaFactor = asDouble(v.get("delta_factor"));

                // fallback di sicurezza (compatibilità)
                if (se.increment == null) se.increment = 1;
                if (se.cooldown == null) se.cooldown = "10s";

                s.symbolOverrides.put(entry.getKey(), se);
            }
        }

        cfg.spikeFilter = s;
    }


	// ----------------------------------------------------
    // DEBUG
    // ----------------------------------------------------
    private static void parseDebug(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("debug"));
        if (map == null) return;

        DebugConfig d = new DebugConfig();
        d.console_book = asBool(map.get("console_book"));
        d.console_tick = asBool(map.get("console_tick"));
        d.console_spike = asBool(map.get("console_spike"));
        d.console_signal = asBool(map.get("console_signal"));
        cfg.debug = d;
    }

    // ----------------------------------------------------
    // TELEGRAM
    // ----------------------------------------------------
    private static void parseTelegram(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("telegram"));
        if (map == null) return;

        TelegramConfig t = new TelegramConfig();
        t.enabled = asBool(map.get("enabled"));
        t.token = str(map.get("token"));
        t.chat_id = new Long(map.get("chat_id")+"");
        t.frequency = str(map.get("frequency"));
        t.report = str(map.get("report"));

        var show = asMap(map.get("show"));
        if (show != null) {
            TelegramShowConfig s = new TelegramShowConfig();
            s.open_positions = asBool(show.get("open_positions"));
            s.pnl_today = asBool(show.get("pnl_today"));
            s.exposure = asBool(show.get("exposure"));
            s.closed_count_today = asBool(show.get("closed_count_today"));
            s.delta_usd = asBool(show.get("delta_usd"));
            s.delta_pct = asBool(show.get("delta_pct"));
            s.investment = asBool(show.get("investment"));
            t.show = s;
        }

        cfg.telegram = t;
    }

    // ----------------------------------------------------
    // TRADE_RULES (strict override + disable)
    // ----------------------------------------------------
    private static void parseTradeRules(Map<String,Object> root, Config cfg) {
        var tr = asMap(root.get("trade_rules"));
        if (tr == null) throw new RuntimeException("Missing trade_rules");

        TradeRulesConfig trc = new TradeRulesConfig();

        trc.defaultRules = parseTradeEntry(asMap(tr.get("default")));

        trc.symbolOverrides = new HashMap<>();

        for (var e : tr.entrySet()) {
           // if (e.getKey().equals("default")) continue;

            var m = asMap(e.getValue());
            TradeRuleEntry entry = parseTradeEntry(m);

            if (!sellComplete(entry)) {
                log.warning("Symbol " + e.getKey() + " disabled → sell rule incomplete");
                continue;
            }

            trc.symbolOverrides.put(e.getKey(), entry);
        }

        cfg.tradeRules = trc;
    }

    private static TradeRuleEntry parseTradeEntry(Map<String,Object> m) {
        if (m == null) return null;

        TradeRuleEntry e = new TradeRuleEntry();

        if (m.containsKey("buy"))
            e.buy = parseBuy(asMap(m.get("buy")));

        if (m.containsKey("sell"))
            e.sell = parseSell(asMap(m.get("sell")));

        return e;
    }

    private static BuyRule parseBuy(Map<String,Object> m) {
        if (m == null) return null;
        BuyRule b = new BuyRule();
        b.spike_count = (int) asDouble(m.get("spike_count"));
        b.min_vol_usd = asDouble(m.get("min_vol_usd"));
        b.min_pressure = (int) asDouble(m.get("min_pressure"));
        b.max_spread_pct = asDouble(m.get("max_spread_pct"));
        return b;
    }

    private static SellRule parseSell(Map<String,Object> m) {
        if (m == null) return null;
        SellRule s = new SellRule();
        s.stop_loss_pct = asDouble(m.get("stop_loss_pct"));
        s.take_profit_pct = asDouble(m.get("take_profit_pct"));
        return s;
    }

    private static boolean sellComplete(TradeRuleEntry e) {
        if (e == null) return false;
        if (e.sell == null) return false;
        return e.sell.stop_loss_pct != 0 && e.sell.take_profit_pct != 0;
    }

    // ----------------------------------------------------
    // PORTFOLIO
    // ----------------------------------------------------
    private static void parsePortfolio(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("portfolio"));
        if (map == null)
            throw new RuntimeException("Missing portfolio");

        PortfolioConfig p = new PortfolioConfig();
        p.initial_cash_usd = asDouble(map.get("initial_cash_usd"));

        var alloc = asMap(map.get("allocation"));
        if (alloc == null)
            throw new RuntimeException("Missing portfolio.allocation");

        AllocationConfig a = new AllocationConfig();
        a.mode = str(alloc.get("mode"));
        a.pct = asDouble(alloc.get("pct"));
        a.fixed_usd = asDouble(alloc.get("fixed_usd"));
        a.fixed_unit = asDouble(alloc.get("fixed_unit"));
        p.allocation = a;

        var pnl = asMap(map.get("pnl"));
        if (pnl != null) {
            PnlConfig pn = new PnlConfig();
            pn.include_unrealized = asBool(pnl.get("include_unrealized"));
            p.pnl = pn;
        }

        cfg.portfolio = p;
    }

    // ----------------------------------------------------
    // ROLL
    // ----------------------------------------------------
    private static void parseRoll(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("roll"));
        if (map == null) return;

        RollConfig r = new RollConfig();
        r.mode = str(map.get("mode"));
        r.time = str(map.get("time"));
        r.timezone = str(map.get("timezone"));
        r.carry_open = asBool(map.get("carry_open"));
        cfg.roll = r;
    }

    // ----------------------------------------------------
    // XLSX
    // ----------------------------------------------------
    private static void parseXlsx(Map<String,Object> root, Config cfg) {
        var map = asMap(root.get("xlsx"));
        if (map == null) return;

        XlsxConfig x = new XlsxConfig();
        x.enabled = asBool(map.get("enabled"));
        x.directory = str(map.get("directory"));
        x.split_by_day = asBool(map.get("split_by_day"));

        var sh = asMap(map.get("sheets"));
        if (sh != null) {
            XlsxSheetsConfig s = new XlsxSheetsConfig();
            s.open = str(sh.get("open"));
            s.closed = str(sh.get("closed"));
            s.equity = str(sh.get("equity"));
            x.sheets = s;
        }

        cfg.xlsx = x;
    }

    // ----------------------------------------------------
    // VALIDATION + FILTER
    // ----------------------------------------------------
    private static void validateAndFilter(Config cfg) {

        if (cfg.symbols == null || cfg.symbols.list.isEmpty())
            throw new RuntimeException("No symbols defined");

        if (cfg.tradeRules == null)
            throw new RuntimeException("No trade_rules");

        List<String> filtered = new ArrayList<>();

        for (String s : cfg.symbols.list) {

            boolean hasDefault = cfg.tradeRules.defaultRules != null;
            boolean hasOverride = cfg.tradeRules.symbolOverrides != null &&
                                  cfg.tradeRules.symbolOverrides.containsKey(s);

            // caso 1: strict override richiede default? (NO con tua scelta)
            if (!hasDefault && !hasOverride) {
                log.warning("Symbol " + s + " disabled → no trade rules (strict)");
                continue;
            }

            // caso 2: override presente ma già invalidato nel loader
            // (es: sell incomplete)
            // è stato scartato in parseTradeRules
            if (cfg.tradeRules.symbolOverrides != null &&
                !cfg.tradeRules.symbolOverrides.containsKey(s)) {

                // Questo caso succede se override era definito,
                // ma è stato rimosso per incompletezza SELL
                if (!hasDefault) {
                    log.warning("Symbol " + s + " disabled → override incomplete and no default");
                    continue;
                }
            }

            // se arriva qui → simbolo valido
            filtered.add(s);
        }

        if (filtered.isEmpty())
            throw new RuntimeException("All symbols disabled → no trading possible (strict)");

        cfg.symbols.list = filtered;
    }

    private static void validateAllocation(AllocationConfig a) {
        if (a.mode == null)
            throw new RuntimeException("allocation.mode missing");

        switch (a.mode) {
            case "pct":
                if (a.pct <= 0)
                    throw new RuntimeException("allocation.pct missing/invalid");
                break;

            case "fixed":
                if (a.fixed_usd <= 0)
                    throw new RuntimeException("allocation.fixed_usd missing/invalid");
                break;

            case "unit":
                if (a.fixed_unit <= 0)
                    throw new RuntimeException("allocation.fixed_unit missing/invalid");
                break;

            default:
                throw new RuntimeException("Unknown allocation.mode: " + a.mode);
        }
    }

    // ----------------------------------------------------
    // UTILITIES
    // ----------------------------------------------------
    @SuppressWarnings("unchecked")
    private static Map<String,Object> asMap(Object o) {
        if (o == null) return null;
        return (Map<String,Object>) o;
    }

    private static double asDouble(Object o) {
        if (o == null) return 0;
        return Double.parseDouble(String.valueOf(o));
    }
    private static double asInt(Object o) {
        if (o == null) return 0;
        return Integer.parseInt(String.valueOf(o));
    }

    private static boolean asBool(Object o) {
        if (o == null) return false;
        return Boolean.parseBoolean(String.valueOf(o));
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
    
    private static long parseDurationMs(String s) {
        if (s == null || s.isEmpty()) return 0;
        s = s.trim().toLowerCase();

        // formati supportati:
        //  30s  → secondi
        //  10m  → minuti
        //  200ms → millisecondi
        //  1h  → ore
        if (s.endsWith("ms"))  return Long.parseLong(s.replace("ms",""));
        if (s.endsWith("s"))   return Long.parseLong(s.replace("s","")) * 1000;
        if (s.endsWith("m"))   return Long.parseLong(s.replace("m","")) * 60_000;
        if (s.endsWith("h"))   return Long.parseLong(s.replace("h","")) * 3600_000;

        // fallback ISO8601 Duration (es. PT30S)
        try {
            return Duration.parse(s).toMillis();
        } catch(Exception ex) { }

        throw new IllegalArgumentException("Invalid duration: " + s);
    }
}
