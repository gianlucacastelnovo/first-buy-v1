package com.crypto.bot;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

import org.yaml.snakeyaml.Yaml;

import com.crypto.bot.engine.BotEngine;
import com.crypto.bot.telegram.TelegramClientOld;
import com.crypto.bot.ws.BinanceWS;
import com.crypto.bot.ws.BinanceWS.BookHandler;

public class Main {
	
	static String getSuffix(String[] args){
		
		try {return args[0];}catch(Exception e ) {e.printStackTrace();return "";}
	}

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {

        // --- 1. Load config.yaml ---
    	Yaml yaml = new Yaml();
    	Map<String, Object> cfg = null;
     
    	String argPath = System.getProperty("config", "src/main/resources/config.yaml");

    	File f = new File(argPath);
    	if (!f.exists()) {
    	  //  throw new RuntimeException("Non trovo config: " + f.getAbsolutePath());
    	}

    	try (InputStream in = new FileInputStream(f)) {
    	    cfg = yaml.load(in);
    	}

    	// fallback per Eclipse/dev
    	if (cfg == null) {
    	    InputStream in = Main.class.getClassLoader().getResourceAsStream("config.yaml");//se non è eclipse cerca a livello di jar
    	    if (in != null) {
    	        cfg = yaml.load(in);
    	    }
    	}

    	if (cfg == null) {
    	    throw new RuntimeException("Impossibile trovare config.yaml");
    	}
        // 2) Symbols → SPOT USDC default, fallback USDT
        List<String> symbols = (List<String>) cfg.get("symbols");
        List<String> streams = new ArrayList<>();

        for (String s : symbols) {
            String base = s.toUpperCase();

            String usdc = base + "USDC";
            if (checkBinanceSpot(usdc)) {
                streams.add(usdc);
                System.out.println("[MAP] " + base + " → USDC");
                continue;
            }

            String usdt = base + "USDT";
            if (checkBinanceSpot(usdt)) {
                streams.add(usdt);
                System.out.println("[MAP] " + base + " → USDT (fallback)");
                continue;
            }

            System.out.println("[DROP] " + base + " no USDC/USDT spot");
        }

        if (streams.isEmpty()) {
            System.err.println("No SPOT streams → exit");
            return;
        }

        // 3) Telegram
        Map<String,Object> tgCfg = (Map<String,Object>) cfg.get("telegram");
        TelegramClientOld tg = new TelegramClientOld(
                (String) tgCfg.get("token"),
                (String) tgCfg.get("chat_id")
        );

        // 4) windows sec
        List<String> winStr = (List<String>) cfg.get("windows");
        List<Integer> windowsSec = new ArrayList<>();
        for (String w : winStr) windowsSec.add(parseSec(w));

        // 5) thresholds
        Map<String,Object> thr = (Map<String,Object>) cfg.get("thresholds");
        double spikeThr = ((Number) thr.get("spike")).doubleValue();
        double dumpThr  = ((Number) thr.get("dump")).doubleValue();

        // 6) spike_filter default + per-symbol override
        Map<String,Object> sf = (Map<String,Object>) cfg.get("spike_filter");
        Map<String,Object> def = (Map<String,Object>) sf.get("default");

        double defaultCooldown = parseSecTime(def.get("cooldown"));
        double defaultIncrement = ((Number) def.get("increment")).doubleValue();

        BotEngine engine = new BotEngine(
                tg, windowsSec, spikeThr, dumpThr,
                defaultCooldown, defaultIncrement
        );

        Map<String,Object> sfSym = (Map<String,Object>) sf.get("symbols");
        if (sfSym != null) {
            for (String k : sfSym.keySet()) {
                Map<String,Object> p = (Map<String,Object>) sfSym.get(k);
                double cd = parseSecTime(p.get("cooldown"));
                double inc = ((Number) p.get("increment")).doubleValue();
                engine.setSymbolFilter(k.toUpperCase(), cd, inc);
                System.out.println("[FILTER] " + k + " cd=" + cd + " inc=" + inc);
            }
        }

        // 7) debug flags
        Map<String,Object> dbg = (Map<String,Object>) cfg.get("debug");
        boolean dbgBook   = getBool(dbg, "console_book", false);
        boolean dbgTick   = getBool(dbg, "console_tick", false);
        boolean dbgSpike  = getBool(dbg, "console_spike", false);
        boolean dbgSignal = getBool(dbg, "console_signal", false);

        engine.setDebug(dbgBook, dbgSpike, dbgSignal, dbgTick);

        // 8) ws reconnect timing
        Map<String,Object> timing = (Map<String,Object>) cfg.get("timing");
        int reconnectSec = parseSecTime(timing.get("reconnect_delay")).intValue();

        // 9) handlers
        BiConsumer<String,Double> onPrice = engine::onPrice;
        BookHandler onBook = engine::onBook;

        BinanceWS wsClient = new BinanceWS(streams, onPrice, onBook, reconnectSec);

        // 10) startup TG
        tg.sendLines(
                "🚀 BOT START (Binance SPOT)",
                "Symbols: " + streams,
                "Windows: " + windowsSec,
                "Spike: " + spikeThr + "% Dump: " + dumpThr + "%",
                "FilterB: cd=" + defaultCooldown + "s inc=" + defaultIncrement
        );

        // 11) run forever
        wsClient.start();
        while (true) TimeUnit.HOURS.sleep(1);
    }

    /**
     * Binance SPOT symbol check stub
     * -> ritorna sempre true per ora
     * (posso attivare exchangeInfo reale se vuoi)
     */
    private static boolean checkBinanceSpot(String symbol) {
        return true;
    }

    private static int parseSec(String s) {
        s = s.trim().toLowerCase();
        if (s.endsWith("s")) s = s.substring(0, s.length()-1);
        return Integer.parseInt(s);
    }

    private static Double parseSecTime(Object o) {
        if (o instanceof Number) return ((Number)o).doubleValue();
        if (o instanceof String) {
            String s = ((String) o).trim().toLowerCase();
            if (s.endsWith("s")) s = s.substring(0, s.length()-1);
            return Double.parseDouble(s);
        }
        return 0.0;
    }

    private static boolean getBool(Map<String,Object> m, String k, boolean def) {
        if (m == null) return def;
        Object v = m.get(k);
        return (v instanceof Boolean) ? (Boolean) v : def;
    }
}