package com.crypto.bot;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.yaml.snakeyaml.Yaml;

import com.crypto.bot.config.Config;
import com.crypto.bot.config.ConfigLoader;
import com.crypto.bot.engine.BuyEngine;
import com.crypto.bot.engine.PortfolioEngine;
import com.crypto.bot.engine.SellEngine;
import com.crypto.bot.engine.SpikeCounter;
import com.crypto.bot.engine.SpikeEngine;
import com.crypto.bot.model.PortfolioSnapshot;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.model.TradeClosed;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.report.XlsxWriter;
import com.crypto.bot.telegram.TelegramClient;
import com.crypto.bot.ws.BinanceWsV1;
import com.crypto.bot.ws.TradeEvent;

public class Main1 {

    private static final Map<String, Position> open = new ConcurrentHashMap<>();
    private static final List<TradeClosed> closed = new CopyOnWriteArrayList<>();
    private static final Map<String, Double> lastPrices = new ConcurrentHashMap<>();

    private static LocalDate currentDay = LocalDate.now(ZoneOffset.UTC);

    public static void main(String[] args) throws Exception {

        // --- 1. Load config.yaml ---
    	Yaml yaml = new Yaml();
    	Map<String, Object> cfg1 = null;
     
    	String argPath = System.getProperty("config", "src/main/resources/config.yaml");

    	File f = new File(argPath);
    	if (!f.exists()) {
    	  //  throw new RuntimeException("Non trovo config: " + f.getAbsolutePath());
    	}
    	   Config cfg =null;
    	try (InputStream in = new FileInputStream(f)) {
    		 cfg = ConfigLoader.load( argPath );
    	}

    	// fallback per Eclipse/dev
    	if (cfg == null) {
    	    InputStream in = Main.class.getClassLoader().getResourceAsStream("config.yaml");//se non è eclipse cerca a livello di jar
    	    if (in != null) {
    			 cfg = ConfigLoader.load( in);
    	    }
    	}

    	if (cfg == null) {
    	    throw new RuntimeException("Impossibile trovare config.yaml");
    	}


        // === portfolio ===
        PortfolioEngine portfolio = new PortfolioEngine(cfg.portfolio.initial_cash_usd);

        // === telegram ===

        //if (cfg.telegram != null && cfg.telegram.token != null ) {
            TelegramClient   client   = new TelegramClient(cfg.telegram.token);
            TelegramReporter telegram =  new TelegramReporter(client);
       // }

        // === xlsx giornaliero ===
        String todayFile = fileNameFor(currentDay);
        AtomicReference<XlsxWriter> xlsxRef = new AtomicReference<>(new XlsxWriter(todayFile));
        xlsxRef.get().initSheets();

        // === engines ===
        SpikeEngine spike = new SpikeEngine(cfg.thresholds.spike, cfg.windows.tradeWindowMs);
        SpikeCounter spikeCounter = new SpikeCounter(cfg.spikeFilter);
        BuyEngine buy = new BuyEngine(portfolio, open,
                cfg.tradeRules.symbolOverrides, cfg.portfolio.allocation, telegram);
        SellEngine sell = new SellEngine(portfolio, open,
                cfg.tradeRules.symbolOverrides, closed, telegram, xlsxRef.get());

        // === websocket binance multi-stream ===
        // === websocket binance multi-stream ===
        // 2) Symbols → SPOT USDC default, fallback USDT

         final Config cff=cfg;
        BinanceWsV1 ws = new BinanceWsV1(cfg.symbols.list, new BinanceWsV1.Listener() {
            @Override
            public void onTrade(TradeEvent te) {
                handleTrade(te,cff, spike, spikeCounter, buy, sell, portfolio);
            }

            @Override
            public void onSymbolsFiltered(List<String> symbols) {
                System.out.println("Final symbols: " + symbols);
            }

            @Override
            public void onError(Throwable t) {
                System.err.println("WS error: " + t.getMessage());
            }

            @Override
            public void onReconnect(int n) {
                System.out.println("Reconnect attempt: " + n);
            }
        });

        ws.start();

        // === scheduler ===
        ScheduledExecutorService sched = Executors.newScheduledThreadPool(2);

        // snapshot telegram ogni 1h
        sched.scheduleAtFixedRate(() -> {
            LocalDate now = LocalDate.now(ZoneOffset.UTC);
            if (!now.equals(currentDay)) {

                // recap telegram
                if (telegram != null) {
                    PortfolioSnapshot recap = makeSnapshot(portfolio);
                    telegram.sendDailyRecap(recap);
                }

                // chiudi file
                XlsxWriter old = xlsxRef.get();
                old.close();

                // nuovo file
                String nextFile = fileNameFor(now);
                XlsxWriter next = new XlsxWriter(nextFile);
                next.initSheets();

                // migra OPEN
                open.values().forEach(next::appendOpen);

                xlsxRef.set(next);
                currentDay = now;
            }
        }, 1, 1, TimeUnit.MINUTES);
        
        sched.scheduleAtFixedRate(() -> {          System.out.println("Telegram...");
            if (telegram != null) {
                PortfolioSnapshot snap = makeSnapshot(portfolio);
                telegram.sendSnapshot(snap);
            }
        }, 0, 5, TimeUnit.MINUTES);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown...");
            try {
                ws.stop();
            } catch (Exception ignore) {}

            try {
                XlsxWriter x = xlsxRef.get();
                if (x != null) x.close();
            } catch (Exception ignore) {}

            sched.shutdown();
            try {
                sched.awaitTermination(3, TimeUnit.SECONDS);
            } catch (InterruptedException ignore) {}
        }));
    }

    private static boolean checkBinanceSpot(String usdc) {
		// TODO Auto-generated method stub
		return true;
	}

	private static void handleTrade(TradeEvent te,Config cfg,
                                    SpikeEngine spike,
                                    SpikeCounter spikeCounter,
                                    BuyEngine buy,
                                    SellEngine sell,
                                    PortfolioEngine portfolio) {

        lastPrices.put(te.symbol, te.price);

        SpikeEntry se = spike.onTrade(te);
        if (se == null) return;
        
        if (Math.abs(se.deltaPct) < cfg.thresholds.spike)
            return;
        
        double sc = spikeCounter.onSpike(se);
        se.spikeCount = sc;

        System.out.printf("[SPIKE] %s Δ=%.2f%% spike=%.2f vol=%.0f pressure=%.1f\n",se.symbol, se.deltaPct, se.spikeCount, se.volUSD, se.pressure);

        double unreal = computeUnrealized(portfolio);
        double equity = portfolio.cash + unreal;
        buy.setEquitySupplier(equity);

        buy.tryBuy(se);
        sell.trySell(se.symbol, se.price);
    }

    private static double computeUnrealized(PortfolioEngine portfolio) {
        double sum = 0.0;
        for (var p : open.values()) {
            Double last = lastPrices.get(p.symbol);
            if (last != null) {
                sum += (last - p.entryPrice) * p.qty;
            }
        }
        return sum;
    }

    private static PortfolioSnapshot makeSnapshot(PortfolioEngine portfolio) {
        PortfolioSnapshot s = new PortfolioSnapshot();
        double unreal = computeUnrealized(portfolio);
        double equity = portfolio.cash + unreal;
        s.cash = portfolio.cash;
        s.unrealized = unreal;
        s.equity = equity;
        s.closedCount = closed.size();
        s.timestamp = System.currentTimeMillis();

        double exposure = 0.0;
        for (var p : open.values()) {
            Double last = lastPrices.get(p.symbol);
            if (last != null) exposure += p.qty * last;
        }
        s.exposurePct = (equity == 0) ? 0 : (exposure / equity) * 100.0;

        return s;
    }

    private static String fileNameFor(LocalDate d) {
        return "trades-" + d.toString() + ".xlsx";
    }
}