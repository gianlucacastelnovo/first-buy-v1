package com.crypto.bot;

import java.net.http.WebSocket;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.crypto.bot.config.Config;
import com.crypto.bot.engine.BuyEngine;
import com.crypto.bot.engine.MarketScanEngine;
import com.crypto.bot.engine.PortfolioEngine;
import com.crypto.bot.engine.SellEngine;
import com.crypto.bot.engine.SpikeCounter;
import com.crypto.bot.engine.SpikeEngine;
import com.crypto.bot.model.CryptoSignal;
import com.crypto.bot.model.PortfolioSnapshot;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.model.TradeClosed;
import com.crypto.bot.model.TradeSuggestionContext;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.report.XlsxWriter;
import com.crypto.bot.telegram.TelegramClient;
import com.crypto.bot.ws.BinanceWsBook;
import com.crypto.bot.ws.BinanceWsV1;
import com.crypto.bot.ws.TradeEvent;
import com.crypto.util.SuggestionFolderUtil;

import okhttp3.Response;

public class Simulator01 {

	//private  final Map<String, Position> open = new ConcurrentHashMap<>();
    private  final List<TradeClosed> closed = new CopyOnWriteArrayList<>();
    //private  final Map<String, Double> lastPrices = new ConcurrentHashMap<>();
    private  final Map<String, Double> lastPrintedDeltaPct = new HashMap<>();
    private  final  Map<String, Long> lastPrintedTime = new HashMap<>();
    private LocalDate currentDay = LocalDate.now(ZoneOffset.UTC);
    private TelegramReporter telegram; 
    private MarketScanEngine  marketScan;

    private TelegramClient tgr;

    
    
    public Simulator01() {
		super();
	}
    
    public  void run(Config cfg ) throws Exception {


    	if (cfg == null) {
    	    throw new RuntimeException("Impossibile trovare config.yaml");
    	}


        // === portfolio ===
        PortfolioEngine portfolio = new PortfolioEngine(cfg);

        tgr   = new TelegramClient(cfg.telegram.token,cfg.telegram.chat_id+"");
        telegram =  new TelegramReporter(tgr,portfolio.getPorfolioName());
        marketScan = new MarketScanEngine(portfolio.getTickHistory());


        // === xlsx giornaliero ===
        String todayFile = fileNameFor(currentDay);
        AtomicReference<XlsxWriter> xlsxRef = new AtomicReference<>(new XlsxWriter(todayFile));
        xlsxRef.get().initSheets();

      
   
        // === engines ===
        SpikeEngine spikeEngine = new SpikeEngine( cfg.thresholds.spike, cfg.windows.tradeWindowMs, cfg ); 
        SpikeCounter spikeCounter = new SpikeCounter(cfg.spikeFilter);
        TradeSuggestionContext ctx =new TradeSuggestionContext("C:\\work\\test\\try2buy_v1\\suggerimenti", cfg.simulationId,"MARGIN_CROSS", false);
        SuggestionFolderUtil.clearSuggestions(ctx.suggestionBaseDir);
        BuyEngine    buy  = new BuyEngine(portfolio,  cfg.tradeRules.symbolOverrides, cfg.portfolio.allocation, telegram,ctx);
        SellEngine   sell = new SellEngine(portfolio,  cfg.tradeRules.symbolOverrides, closed, telegram, xlsxRef.get(),ctx);

      //  List<String> symbols = Arrays.asList("BTCUSDT", "ETHUSDT");
         
        BinanceWsBook bookWs = new BinanceWsBook(
        		cfg.symbols.list,
                new BinanceWsBook.Listener() {

                    @Override
                    public void onBook(String symbol, double bid, double ask) {
//                        System.out.println(
//                                "BOOK " + symbol +
//                                " BID=" + bid +
//                                " ASK=" + ask
//                        );
                    }

                    @Override
                    public void onError(Throwable t) {
                        System.err.println("ERROR:");
                        t.printStackTrace();
                    }

                    @Override
                    public void onInfo(String msg) {
                        System.out.println("INFO: " + msg);
                    }
                }
        );

        bookWs.connect();    
        Thread.sleep(8000);
        
         
        

         final Config cff=cfg;
        BinanceWsV1 ws = new BinanceWsV1(cfg.symbols.list, new BinanceWsV1.Listener() {
            @Override
            public void onTrade(TradeEvent te) {
                handleTrade(te,cff,spikeEngine, spikeCounter, buy, sell, portfolio,bookWs);
            }

            @Override
            public void onSymbolsFiltered(List<String> symbols) {
              //  System.out.println("Final symbols: " + symbols);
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
        long now1 = System.currentTimeMillis();
        long periodMs = 2 * 60 * 1000;

        long delay = periodMs - (now1 % periodMs);   

        
        sched.scheduleAtFixedRate(() -> { 
            if (telegram != null) {
                PortfolioSnapshot snap = makeSnapshot(portfolio);
                telegram.sendSnapshot(snap,2);
            }
        }, delay, periodMs, TimeUnit.MILLISECONDS);
        
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor();
        //MANDA SEGNALI PER CRYPTO- TODO
        exec.scheduleAtFixedRate(() -> {
            List<CryptoSignal> signals = marketScan.scan();
            telegram.sendCryptoSignals(signals);
        }, 10, 10, TimeUnit.MINUTES);
        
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
    
    boolean checkLastPrinded = true;
    
	private   void handleTrade(TradeEvent te,Config cfg,
                                    SpikeEngine spike,
                                    SpikeCounter spikeCounter,
                                    BuyEngine buy,
                                    SellEngine sell,
                                    PortfolioEngine portfolio,BinanceWsBook bookWs) {

		
		if(te.qty*te.price<200) return ;//non vale la pena
		portfolio.lastPrices.put(te.symbol, te.price);
	    portfolio.calcRisk();
        // update market memory (MODE-5)
        portfolio.onMarketTick(te);

        // CALCOLA IL RISCHIO QUI includere la logica vendi tutto o  non comprare piu 
        
        SpikeEntry se = spike.onTrade(te,bookWs);
        if (se == null)
        	return;
  
     // FILTER LAYER (anti-spam) se no scrive stesse righe spostare su ontgtrade
        String sym = se.symbol;
        double dd = se.deltaPct;
        long now = System.currentTimeMillis();

        Double ld = lastPrintedDeltaPct.get(sym);
        Long lt = lastPrintedTime.get(sym);
        
		if (checkLastPrinded) { // filtro delta (edge-ish)
			if (ld != null && Math.abs(dd - ld) < 0.05)
				return;

			// filtro tempo (cooldown)
			if (lt != null && (now - lt) < 1000)
				return;
			// END FILTER
		}       
        if (se != null && se.alert != null&&  cfg.simulationId.equals("SIM-01")) {

            // console highlight rosso
            System.out.println("\u001B[31m" + "==================== ALERT ====================" + "\u001B[0m");
            System.out.println("\u001B[31m" + se.alert + "\u001B[0m");
            System.out.println("\u001B[31m" + "================================================" + "\u001B[0m");

            // telegram (senza colori ANSI)
            tgr.send("⚠️⚠️⚠️⚠️⚠️⚠️⚠️⚠️⚠️ \n" + se.alert);
        }
        //       thresholds:spike:  0.20  /  dump:  -0.20
        double d = se.deltaPct;
        if (d >= 0) {
            if (d < (cfg.thresholds.spike*0.5) && se.pressure<50 ) {//Sta tornando indietro&& se.pressure<50
            	se.spikeCount--;
                return; // UP rumoroso → scarta
            }
        } else {
            if (d > cfg.thresholds.dump) {
               return; // DEVE PASASSAR SE NO NON DECREMENTO LO SPIKE TUTTI i delta negativi? verificare -->si poi pero' diminuisoc il count solo se cn  molto volume
            }
        }
        //
        double sc = spikeCounter.onSpike(se);
        se.spikeCount = sc;
//        if (Math.abs(se.deltaPct) < 0.1) {
//            return; // oppure continue se sei in un loop
//        }
       
        String tag = (d < 0) ? "[DUMP]" : "[SPIKE]";tag=portfolio.simulationId+":"+tag;
        if(d>0 && te.buyerMaker==false)
        	System.out.printf(
        		    "%s %s Δ=%.2f%% spike=%s P=%.4f PRICE=%.8f vol=%.0f pressure=%s M=%s spread=%.3f%%%n",
        		    tag, se.symbol, d, (int)se.spikeCount, se.simPrice, se.price, se.volUSD,
        		    (int)se.pressure, (te.buyerMaker ? "SELL" : "BUY"), se.spreadPct
        		);
		if (checkLastPrinded) { // filtro delta (edge-ish)
        //Se lo scritto in consolo da poco tempo e delta è sempre l ostesso
        lastPrintedDeltaPct.put(sym,dd);
        lastPrintedTime.put(sym,now);
		}
		
        double unreal = computeUnrealized(portfolio);
        double equity = portfolio.cash + unreal;
        buy.setEquitySupplier(equity);

        // POST SIGNAL — prima controlli sell
        boolean reset = sell.trySell(se.symbol, se.price,se.spikeCount,se);


   
            // POI controlli risk su buy
//            if (portfolio.riskScore <= -1.0  ) {//solo portfolio.riskScore <= -1.0  o anche   se.pressure < 70
//                System.out.printf("[RISK BLOCK] risk="+ portfolio.riskScore+" spike=%.1f → skip buy%n"    , se.spikeCount);
//                return; // blocca solo buy
//            }

           // solo questo viene bloccato
            if( reset )
          	   spikeCounter.resetCounter(se.symbol );//se compro reset counter
            else   buy.tryBuy(se); 
   
    }

    private  double computeUnrealized(PortfolioEngine portfolio) {
        double sum = 0.0;
        for (var p : portfolio.open.values()) {
            Double last = portfolio.lastPrices.get(p.symbol);
            if (last != null) {
                sum += (last - p.entryPrice) * p.qty;
            }
        }
        return sum;
    }
    
    private PortfolioSnapshot makeSnapshot(PortfolioEngine portfolio) {
        PortfolioSnapshot snap = new PortfolioSnapshot();
    	//Aggiorno con quello del main
//        portfolio.updateLastPrices(lastPrices);
        // aggiorna currentPrice delle open ne engine
        for (Position p :  portfolio.open.values()) {
            Double last =  portfolio.getLastPrices().get(p.symbol);
            if (last != null) p.currentPrice = last;
        }
   
        snap.simulationId = portfolio.simulationId;
        snap.timestamp = System.currentTimeMillis();

        snap.initialCapital = portfolio.initialCapital;
        snap.cash = portfolio.cash;

        snap.unrealized      = portfolio.computeUnrealized();
        snap.equity          = portfolio.computeEquity();
        snap.positionsValue  = portfolio.computePositionsValue();
        snap.totalCapital    = portfolio.computeTotalCapital();
        snap.pnlAbsolute     = portfolio.computePnlAbsolute();
        snap.pnlPercentage   = portfolio.computePnlPercentage();
        snap.exposurePct     = portfolio.computeExposurePct();

        snap.closedCount = portfolio.closed.size();
        //Servono per send telegram
        snap.open = new HashMap<>(portfolio.open);
        snap.closed = new HashMap<>(portfolio.closed);

        snap.riskScore = portfolio.riskScore;

        return snap;
    }

    private static String fileNameFor(LocalDate d) {
        return "trades-" + d.toString() + ".xlsx";
    }
}