package com.crypto.bot.engine;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.crypto.bot.config.Config;
import com.crypto.bot.config.SpikeFilterConfig;
import com.crypto.bot.config.SpikeFilterEntry;
import com.crypto.bot.config.SymbolsConfig;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.spike.VerifySpikeCooldown;
import com.crypto.bot.util.DateTimeUtil;
import com.crypto.bot.ws.BinanceWsBook;
import com.crypto.bot.ws.TradeEvent;

public class SpikeEngine {
	private final Map<String, Double> marketPriceCache = new ConcurrentHashMap<>();
    private final long windowMs;
    public final double spikeThreshold;

    private long cooldownMs = 10_000; // 120 sec (cambialo come vuoi)
	private Config cfg;
	Map<String, Double> lastBid = new ConcurrentHashMap<>();
	Map<String, Double> lastAsk = new ConcurrentHashMap<>();
	private final Map<Long, Long> tendenzaMap = new ConcurrentHashMap<>();
	private final Map<Long, Long> tendenza2Map = new ConcurrentHashMap<>();
	private final Map<Long, Long> tendenza3Map = new ConcurrentHashMap<>();
	private final Map<Long, Long> tendenza4Map = new ConcurrentHashMap<>();
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

public void startTendenzaLogger() {
    scheduler.scheduleAtFixedRate(() -> {
        long now = System.currentTimeMillis();
        long value = tendenza;    long value2 = tendenza2;    long value3 = tendenza3;    long value4 = tendenza4;

       // System.out.println("SUPERO THRSHOULD = " + value+"  PREDOMINANZA_buy = " + value2+ "PREDOMINANZA_vol_buy= " + value3+"  TICK sum BUYER-SELLER = " + value4);

        tendenzaMap.put(now, value);  tendenza2Map.put(now, value2);  tendenza3Map.put(now, value3);  tendenza4Map.put(now, value4);
        tendenza=0;  tendenza2=0;   tendenza3=0;  tendenza4=0;
    }, 1, 30, TimeUnit.MINUTES);
}
public long tendenza=0;//se suera threshouldspike
public long tendenza2=0;//somamtoria nella windows dei buyer seller
public long tendenza3=0;//predominanza volume pump dump
public long tendenza4=0;//ultimo buyer simile a 2 ma spigoloso
 // Mappa dei verifiers per symbol
    private final Map<String, VerifySpikeCooldown> cooldownVerifiers = new HashMap<>();
    private final Map<String, Long> cooldownMap = new ConcurrentHashMap<>();

    private void initCooldownVerifiers(SymbolsConfig symbolsCfg) {

        for (String sym : symbolsCfg.list) {

            // resolve dal cfg centrale (YAML)
            SpikeFilterEntry entry = cfg.spikeFilter.resolveEntry(sym);
            VerifySpikeCooldown.Mode mode = cfg.spikeFilter.resolveMode(sym);

            long cdMs = DateTimeUtil.parseDurationMs(entry.cooldown);

            // nuovo: delta factor per-symbol (fallback → default → 1.5)
            double df = cfg.spikeFilter.resolveDeltaFactor(sym);
            cooldownMap.put(sym, cdMs);
            cooldownVerifiers.put(sym,
                new VerifySpikeCooldown(mode, cdMs, spikeThreshold, df)
            );

            // DEBUG init
//            System.out.printf(
//                "[CooldownInit] %s mode=%s cooldown=%s(%dms) deltaFactor=%.2f%n",
//                sym, mode, entry.cooldown, cdMs, df
//            );
        }

        System.out.println("[CooldownInit] total verifiers=" + cooldownVerifiers.size());
    }

	public SpikeEngine(double spikeThreshold, long windowMs, Config cfg) {

		this.spikeThreshold = spikeThreshold; // es: 0.3% (UP)
		this.windowMs = windowMs; // finestra temporale spike
		this.cfg = cfg; // config completa (YAML)

// Inizializza cooldown solo per simboli definiti in YAML
		if (cfg.symbols != null) {
			initCooldownVerifiers(cfg.symbols);
		}
		startTendenzaLogger();

}  
	private class Tick {
	    double price;
	    double qty;
	    double total;       // qty * price
	    boolean buyerMaker;
	    long ts;
	    String symbol;
	}

    private final Map<String, Deque<Tick>> windows = new HashMap<>();

    private double lastPrice = 0.0;
    public SpikeEntry onTrade1(TradeEvent te) {

        long now = te.ts;

        // === append tick ===
        Tick t = new Tick();
        t.price = te.price;
        t.qty = te.qty;
   
        t.ts = now;
        
        Deque<Tick> window= windows.get(te.symbol);
        if (window== null) {
        	window= new ArrayDeque<>();
            windows.put(te.symbol,window);
        }
  
        window.addLast(t);

        // purge window (≈60s su feed 5s)
        long cutoff = now - this.windowMs;//60000
        while (!window.isEmpty() &&  window.peekFirst()!=null && window.peekFirst().ts < cutoff) {
            window.removeFirst();
        }

        if (window.size() < 3) return null;

        double last = te.price;

        // =========================================================
        // 1) BASELINE (per classify, no loop)
        // =========================================================
        int baselineTicks = 12;          // ~60s
        double alphaB = 2.0 / (baselineTicks + 1);

        double emaBaseline = window.getFirst().price;
        int cnt = 0;
        for (Tick x : window) {
            if (++cnt > baselineTicks) break;
            emaBaseline = emaBaseline + alphaB * (x.price - emaBaseline);
        }

        // std baseline
        cnt = 0;
        double sum = 0.0;
        for (Tick x : window) {
            if (++cnt > baselineTicks) break;
            double d = x.price - emaBaseline;
            sum += d * d;
        }

        double stdBaseline = Math.sqrt(sum / baselineTicks);
        double volatilityBaseline = stdBaseline / emaBaseline;

        // pump factor
        double pumpFactor = last / emaBaseline;

        // =========================================================
        // 2) CLASSIFY 3-vie (baseline + dynamics)
        // =========================================================
        MarketClass mc = classify(te.symbol, last, volatilityBaseline, pumpFactor);

        // =========================================================
        // 3) PARAMS OPERATIVI (3-vie)
        // =========================================================
        double alpha;
        int emaTicks;
        int stdTicks;
        double zThresh;

        if (mc == MarketClass.MID) {
            alpha = 2.0 / (4 + 1);  // ema-4
            emaTicks = 6;           // ~30s
            stdTicks = 8;           // ~40s
            zThresh = 2.2;
        } else if (mc == MarketClass.MICRO) {
            alpha = 2.0 / (3 + 1);  // ema-3
            emaTicks = 5;           // ~25s
            stdTicks = 6;           // ~30s
            zThresh = 1.8;
        } else { // ULTRA
            alpha = 2.0 / (2 + 1);  // ema-2
            emaTicks = 4;           // ~20s
            stdTicks = 4;           // ~20s
            zThresh = 1.2;
        }

        // =========================================================
        // 4) EMA OPERATIVA
        // =========================================================
        double ema = window.getFirst().price;
        cnt = 0;
        for (Tick x : window) {
            if (++cnt > emaTicks) break;
            ema = ema + alpha * (x.price - ema);
        }

        // =========================================================
        // 5) STD OPERATIVA
        // =========================================================
        double mean = ema;
        cnt = 0;
        sum = 0.0;
        for (Tick x : window) {
            if (++cnt > stdTicks) break;
            double d = x.price - mean;
            sum += d * d;
        }

        double std = Math.sqrt(sum / stdTicks);
        if (std == 0) return null;

        // =========================================================
        // 6) Z-SCORE (spike + dump)
        // =========================================================
        double z = (last - mean) / std;

        Direction dir = null;
        if (z >= zThresh) {
            dir = Direction.BUY;   // spike
        } else if (z <= -zThresh) {
            dir = Direction.SELL;  // dump
        } else {
            return null;
        }

        // =========================================================
        // 7) VOL OPERATIVA
        // =========================================================
        double vol = std / mean;

        // =========================================================
        // 8) PRESSURE (buy/sell dominance)
        // =========================================================
        double buyVol = 0.0;
        double sellVol = 0.0;
        cnt = 0;
        for (Tick x : window) {
            if (++cnt > stdTicks) break;
            double usd = x.qty * last;
            if (x.buyerMaker) {
                sellVol += usd; // aggressor sell
            } else {
                buyVol += usd;  // aggressor buy
            }
        }
//        if (cnt < 20) {
//            System.out.println(
//              "AGG=" + (te.buyerMaker ? "SELL" : "BUY") +
//              " qty=" + te.qty +
//              " price=" + te.price 
//            );
//        }
        double total = buyVol + sellVol;
        double pressure = 50.0; // neutro
        if (total > 0) {
            double imbalance = (buyVol - sellVol) / total;   // [-1..+1]
            pressure =imbalance ;// (imbalance + 1.0) * 50.0;             // [0..100]
        }

        // =========================================================
        // 9) DELTA
        // =========================================================
        double deltaPct = (last - mean) / mean * 100.0;
        if (deltaPct > 50) deltaPct = 50;
        if (deltaPct < -50) deltaPct = -50;

        // =========================================================
        // 10) OUTPUT
        // =========================================================
        SpikeEntry se = new SpikeEntry();
        se.symbol = te.symbol;
        se.timestamp = now;
        se.price = last;
        se.dir = dir;
        se.zScore = z;
        se.deltaPct = deltaPct;
        se.volUSD = total;
        se.pressure = pressure;
        se.marketClass = mc;

        return se;
    }

    public synchronized  SpikeEntry onTrade (TradeEvent te, BinanceWsBook bookWs) {

        long now = te.ts;

        Tick t = new Tick();
        t.price = te.price;
        t.qty = te.qty;
        t.total = t.price * t.qty;
        t.buyerMaker = te.buyerMaker;
        t.ts = now;
        t.symbol=te.symbol;

        Deque<Tick> window= windows.get(te.symbol);
        if (window== null) {
        	window= new ArrayDeque<>();
            windows.put(te.symbol,window);
        }
  
        window.addLast(t);
        lastPrice = te.price;
        
     // update last price for portfolio valuation
        updatePrice(te.symbol, te.price);
        SpikeEntry se = new SpikeEntry();
     
        se.dir = te.buyerMaker?Direction.SELL:Direction.BUY;   // O MEGLIO UN DUMP E UN PUMP
 
   
        Double bid = bookWs.getBid(te.symbol);
        Double ask = bookWs.getAsk(te.symbol);
        se.spreadPct=-1;
        if (bid != null && ask != null) {
            double mid = (bid + ask) / 2.0;
            se.spreadPct = (ask - bid) / mid * 100.0;
        }

        // purge finestra
        long cutoff = now - windowMs;
        while (!window.isEmpty() && window.peekFirst()!=null && window.peekFirst().ts < cutoff) {
            window.removeFirst();
       // window.clear();
        }

        if (window.size() < 3) {
            return null; // non abbastanza dati
        }
        if ( window == null) {
            // tutti glitch => reset o skip
            return null;
        }
        Tick first = window.peekFirst();//nukl


        if (first == null) {
            // tutti glitch => reset o skip
            return null;
        }
        double p0 = first.price;
        double p1 = lastPrice;
        
     // guardrail per glitch / dati sporchi
        double deltaPct = (p1 - p0) / p0 * 100.0;
        if (deltaPct > 10 || deltaPct < -10 ) {
            return null;
        }


        double vol = 0.0;
        double buyVol = 0.0;
        double sellVol = 0.0;

        // funzione USD per vol
        // nota: assumiamo spot USDC → 1:1
        long tendenzaTmp2a=0;long tendenzaTmp2b=0;
        for (Tick x : window) {
            vol += x.qty * p1;
            if (x.buyerMaker) {
                sellVol += x.qty * x.price; tendenzaTmp2a-=1;
            } else {
                buyVol += x.qty *  x.price ;tendenzaTmp2b+=1;//* p1;x.price
            }
        }
        if(tendenzaTmp2a>0 && window.size()>3)
        tendenza2=tendenzaTmp2b/tendenzaTmp2a;
   
        
        if(!te.buyerMaker) tendenza4+=1;else  tendenza4-=1;
        
        if (deltaPct >= spikeThreshold) //solo spike no dump
    	{tendenza++;
    	
    	}else   	
          return null;//uso  VerifySpikeCooldown
    
        double minVolUsd =cfg.spikeFilter.resolveEntry(te.symbol).minVolUsd; // es. 1500
        double pressure=0;
        double total = buyVol + sellVol;
       // if (total < minVolUsd) {  pressure = 50.0; }
         //else 
            pressure = (buyVol / total) * 100.0;
            
            if(buyVol>sellVol) tendenza3+=1;else  tendenza3-=1;
       // }
            se.symbol = te.symbol;
            se.timestamp = now;
            se.price = p1;
            se.qty = te.qty;
            se.deltaPct = deltaPct;
            se.volUSD = vol;
            se.pressure = pressure;
            se.simPrice = p0;
            se.trendScore =  calcTrendScore(buyVol, sellVol, tendenza, deltaPct);
            String alert = buildAlertIfNeeded(te.symbol, se.deltaPct, se.volUSD, (int) se.pressure, te.buyerMaker,te,se);
            se.alert = alert;

            ensureVerifier(te.symbol); // lazy se non esiste

            VerifySpikeCooldown verifier = cooldownVerifiers.get(te.symbol);

            Long cdUntil = cooldownMap.get(te.symbol);//verificare se doppione nel verifier

            if (!verifier.allow(se, now, cdUntil)) { return null; }// spike debole durante cooldown

            // Spike valido → set cooldown
            cooldownMap.put(te.symbol, now + cooldownMs);

            // consegna spike al cluster
            return se;
    }
    private long lastAlertTs = 0;
    private static final long COOLDOWN_MS_BTC_ALERT = 20_000;

	private int calcTrendScore(double buyVol, double sellVol, long tendenza, double deltaPct) {

		int score = 0;

		// BUY pressure
				double strength = buyVol / (sellVol + 1);
				if (strength > 1.3)
					score += 2;
				if (strength > 1.6)
					score += 2;
				if (strength > 2.0)
					score += 2;
		
		// tendenza (più ticks BUY rispetto SELL)
				if (tendenza > 0)
					score += 1;
				if (tendenza > 3)
					score += 1;
		
		// slope prezzo (usiamo deltaPct come proxy)
				if (deltaPct > 0.3)
					score += 1;
				if (deltaPct > 0.6)
					score += 1;
		
				if (score > 10)
					score = 10;
		return score;
	}
    private String buildAlertIfNeeded(String symbol, double deltaPct, double volUSD, int pressure, boolean buyerMaker, TradeEvent te, SpikeEntry se) {

        // filtro simbolo (per ora BTCUSDC only)
        if ( !"BTCUSDC".equals(symbol) ) {
            return null;
        }

        // filtro spike/dump reale
        if (Math.abs(deltaPct) < 0.1 &&  volUSD < 500_000 ) {//
            return null;
        }

        long now = System.currentTimeMillis();
        if ( ( now - lastAlertTs < COOLDOWN_MS_BTC_ALERT ) ) {
            return null; // skip per evitare spam
        }
        lastAlertTs = now;

        // Tag spike/dump
        String tag = (deltaPct < 0) ? "[DUMP]" : "[SPIKE]";

        // mood strip
        String strip = moodStrip(deltaPct, volUSD, pressure);

        // output telegram
        return String.format(
            "%s %s %sf  Δ=%.2f%% vol=%.0f pressure=%s maker=%s  STRIP=%s trend=%s",  tag,  symbol, te.price, deltaPct, volUSD,   pressure,    (buyerMaker ? "SELL" : "BUY"),strip,se.trendScore);
        //HISTORY POMPAGGIO CON SPIKE E SELL
    }
    private String moodStrip(double deltaPct, double volUSD, int pressure) {
        StringBuilder sb = new StringBuilder();

        double ad = Math.abs(deltaPct);

        // Direzione base (⬆⬇)
        int arrows = 0;
        if (ad >= 0.2 && ad < 0.5) arrows = 2;
        else if (ad < 1.0) arrows = 5;
        else if (ad < 2.0) arrows = 10;
        else arrows = 15; // cap: non vogliamo wall di 50 simboli

        char arrow = (deltaPct >= 0) ? '⬆' : '⬇';
        sb.append(String.valueOf(arrow).repeat(Math.max(0, arrows)));

        // Volumi (🔥💥)
        if (volUSD > 1_500_000) sb.append("🔥");
        if (volUSD > 2_000_000) sb.append("🔥🔥");
        if (volUSD > 3_000_000) sb.append("🔥🔥🔥");   
        if (volUSD > 4_000_000) sb.append("🔥🔥🔥🔥");   
        if (volUSD > 5_000_000) sb.append("🔥🔥🔥🔥🔥");

        // Euforia / Panic (🚀😱)
        if (deltaPct > 2.0 && volUSD > 4_000_000 && pressure < 30) sb.append("🚀");
        if (deltaPct < -2.0 && volUSD > 4_000_000 && pressure > 70) sb.append("😱");

        return sb.toString();
    }
    
    private static final Set<String> MID = Set.of(
    	    "SOLUSDC","FETUSDC","UNIUSDC","LTCUSDC","DOTUSDC","NEARUSDC","SUIUSDC","ICPUSDC","LINKUSDC","XRPUSDC","AVAXUSDC","VETUSDC","TONUSDC","TAOUSDC"
    	);

    	private static final Set<String> MICRO = Set.of(
    	    "TIAUSDC","PENDLEUSDC","CROUSDC","ONDOUSDC","APTOSUSDC",   "ENJUSDC","SEIUSDC","ZBTUSDC","POLUSDC","ZECUSDC","ALGOUSDC","QTUMUSDC","HOLOUSDC","NEOUSDC","HBARUSDC","AXSUSDC","CKBUSDC","IOTAUSDC"
    	);
    public MarketClass classify(String symbol, double price, double volatility, double pumpFactor) {

        // ========== BASELINE STATIC ==========
        MarketClass base;
        if (MID.contains(symbol)) base = MarketClass.MID;
        else if (MICRO.contains(symbol)) base = MarketClass.MICRO;
        else base = MarketClass.ULTRA; // fallback

        MarketClass dyn = base;

        // ========== DYNAMICS SUGGESTIONS ==========

        // 1) se è MID ma pumpFactor > 1.20 → potrebbe diventare MICRO/ULTRA (pump regime)
        if (base == MarketClass.MID && pumpFactor > 1.20) {
            dyn = MarketClass.MICRO;
            suggest(symbol, base, dyn, "pump");
        }

        // 2) se è MICRO ma pumpFactor > 1.30 → è ULTRA (meme mode)
        if (base == MarketClass.MICRO && pumpFactor > 1.30) {
            dyn = MarketClass.ULTRA;
            suggest(symbol, base, dyn, "pump");
        }

        // 3) se è MICRO ma volatility < 0.01 → potrebbe tornare MID (calma/liquidity)
        if (base == MarketClass.MICRO && volatility < 0.01) {
            dyn = MarketClass.MID;
            suggest(symbol, base, dyn, "quiet");
        }

        // 4) se è ULTRA ma volatility < 0.015 → può ridiscendere a MICRO
        if (base == MarketClass.ULTRA && volatility < 0.015) {
            dyn = MarketClass.MICRO;
            suggest(symbol, base, dyn, "cooldown");
        }

        // ritorniamo la baseline senza cambiare le costanti
        return dyn;
    }
//suggerisce se cambia tipologia MID MICRO ULTRA
	private void suggest(String symbol, MarketClass from, MarketClass to, String reason) {
//		System.out.println(
//				"[CLASSIFY-HINT] " + symbol + " potrebbe essere " + to + " (da " + from + ", reason=" + reason + ")");
	}
	
    public MarketClass classify(String symbol) {
        if (MID.contains(symbol)) return MarketClass.MID;
        if (MICRO.contains(symbol)) return MarketClass.MICRO;
        return MarketClass.ULTRA;
    }
    
    public void updatePrice(String symbol, double price) {
        marketPriceCache.put(symbol, price);
    }

    public double getPrice(String symbol) {
        return marketPriceCache.getOrDefault(symbol, 0.0);
    }
    

    private void ensureVerifier(String symbol) {
        if (!cooldownVerifiers.containsKey(symbol)) {

            SpikeFilterEntry entry = cfg.spikeFilter.resolveEntry(symbol);
            VerifySpikeCooldown.Mode mode = cfg.spikeFilter.resolveMode(symbol);

            long cdMs = DateTimeUtil.parseDurationMs(entry.cooldown);

            // nuovo: deltaFactor parametrico
            double df = cfg.spikeFilter.resolveDeltaFactor(symbol);

            // crea il verifier per-symbol
            VerifySpikeCooldown verifier =
                new VerifySpikeCooldown(mode, cdMs, spikeThreshold, df);

            cooldownVerifiers.put(symbol, verifier);

//            System.out.printf(
//                "[CooldownInit-lazy] %s mode=%s cooldown=%s(%dms) deltaFactor=%.2f%n",
//                symbol, mode, entry.cooldown, cdMs, df
//            );
        }
    }
}