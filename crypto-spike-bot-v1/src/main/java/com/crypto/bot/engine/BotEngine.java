package com.crypto.bot.engine;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.crypto.bot.DailySummaryService;
import com.crypto.bot.DailySummaryService.Format;
import com.crypto.bot.telegram.TelegramClientOld;
import com.crypto.bot.util.PriceHistory;

public class BotEngine {
	public static final String RESET = "\u001B[0m";

	public static final String BLACK = "\u001B[30m";
	public static final String RED = "\u001B[31m";
	public static final String GREEN = "\u001B[32m";
	public static final String YELLOW = "\u001B[33m";
	public static final String BLUE = "\u001B[34m";
	public static final String PURPLE = "\u001B[35m";
	public static final String CYAN = "\u001B[36m";
	public static final String WHITE = "\u001B[37m";
    private final TelegramClientOld tg;
    private final List<Integer> windowsSec;

    private final double spikeThreshold;
    private final double dumpThreshold;

    private final double defaultCooldownSec;
    private final double defaultIncrement;

    private final Map<String, Double> symbolCooldown = new HashMap<>();
    private final Map<String, Double> symbolIncrement = new HashMap<>();

    private final Map<String, Double> lastSpikePrice = new HashMap<>();
    private final Map<String, Double> lastDumpPrice = new HashMap<>();

    private final Map<String, Double> lastBid = new HashMap<>();
    private final Map<String, Double> lastAsk = new HashMap<>();
    private final Map<String, Double> lastBidVol = new HashMap<>();
    private final Map<String, Double> lastAskVol = new HashMap<>();

    private boolean dbgBook = false;
    private boolean dbgSpike = false;
    private boolean dbgSignal = false;
    private boolean dbgTick = false;
    
    private boolean sendBookFlag = false;

    private final Map<String, PriceHistory> history = new HashMap<>();
     
    private final DailySummaryService summary = new DailySummaryService( Format.CSV );

    public BotEngine(TelegramClientOld tg,
                     List<Integer> windowsSec,
                     double spikeThreshold,
                     double dumpThreshold,
                     double defaultCooldownSec,
                     double defaultIncrement) {

        this.tg = tg;
        this.windowsSec = windowsSec;
        this.spikeThreshold = spikeThreshold;
        this.dumpThreshold = dumpThreshold;
        this.defaultCooldownSec = defaultCooldownSec;
        this.defaultIncrement = defaultIncrement;

    }

    public void setDebug(boolean dbgBook, boolean dbgSpike, boolean dbgSignal, boolean dbgTick) {
        this.dbgBook = dbgBook;
        this.dbgSpike = dbgSpike;
        this.dbgSignal = dbgSignal;
        this.dbgTick = dbgTick;
    }

    public void setSymbolFilter(String symbol, double cooldownSec, double inc) {
        symbolCooldown.put(symbol, cooldownSec);
        symbolIncrement.put(symbol, inc);
    }

    public void onPrice(String symbol, double price) {
        if (dbgTick) System.out.println("[TICK] " + symbol + " " + price);

        PriceHistory h = history.computeIfAbsent(symbol, k -> new PriceHistory());
        h.add(price);

        double now = System.currentTimeMillis() / 1000.0;

        for (int sec : windowsSec) {
            Double pct = h.deltaPct(sec);
            if (pct == null) continue;

            if (pct >= spikeThreshold) 
            	handleSpike(symbol, price, pct, sec, now);
            else if (pct <= dumpThreshold) handleDump(symbol, price, pct, sec, now);
        }
    }

    private void handleSpike(String symbol, double price, double pct, int sec, double now) {

    
    	
        double cd = symbolCooldown.getOrDefault(symbol, defaultCooldownSec);
        double inc = symbolIncrement.getOrDefault(symbol, defaultIncrement);

        Double lastP = lastSpikePrice.get(symbol);
        if (lastP != null) {
            double diff = ((price - lastP) / lastP) * 100.0;
            if (diff < inc) return;
        }

        PriceHistory h = history.get(symbol);
        Double lastT = h.getLastSpikeTime();
        if (lastT != null && (now - lastT) < cd) return;

        lastSpikePrice.put(symbol, price);
        h.setLastSpikeTime(now);

//        if (dbgSignal) 
//        	System.out.println("[SIGNAL] SPIKE " + symbol +
//                " +" + fmt(pct) + "% in " + sec + "s");
        summary.update(symbol, true, false);
        if (dbgSpike) {    	    
   	                   System.out.println(CYAN +"[SPIKE] " + symbol + " +" + fmtPer(pct) + "% in " + sec + "s "+ price + summary.getDelta(symbol) +RESET);
   	                  }

        tg.send("🟢 " + symbol +   " +" + fmtPer(pct) + "% [" + sec + "s] "+ price+ summary.getDelta(symbol));
        
		if( sendBookFlag)
		        sendBookInfo(symbol);
        

    }

    private void handleDump(String symbol, double price, double pct, int sec, double now) {

 
    	
        double cd = symbolCooldown.getOrDefault(symbol, defaultCooldownSec);
        double inc = symbolIncrement.getOrDefault(symbol, defaultIncrement);

        Double lastP = lastDumpPrice.get(symbol);
        if (lastP != null) {
            double diff = ((lastP - price) / lastP) * 100.0;
            if (diff < inc) return;
        }

        PriceHistory h = history.get(symbol);
        Double lastT = h.getLastDumpTime();
        if (lastT != null && (now - lastT) < cd) return;

        lastDumpPrice.put(symbol, price);
        h.setLastDumpTime(now);

//        if (dbgSignal) System.out.println("[SIGNAL] DUMP " + symbol +
//                " " + fmt(pct) + "% in " + sec + "s");

        summary.update(symbol, false, true);
        if (dbgSpike) {        
        	            System.out.println(RED +"[DUMP] " + symbol + " " + fmtPer(pct) + "% in " + sec + "s "+ price + summary.getDelta(symbol) + RESET);       
                        }

        tg.send("🔴 " + symbol +  " " + fmtPer(pct) + "% [" + sec + "s] "+ price +summary.getDelta(symbol));
        if(symbol.contains("BTC") && pct >0.1)
            tg.send("🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴 ");

        if( sendBookFlag)
            sendBookInfo(symbol);
    }

    public void onBook(String symbol, double bid, double bidVol, double ask, double askVol) {
        lastBid.put(symbol, bid);
        lastAsk.put(symbol, ask);
        lastBidVol.put(symbol, bidVol);
        lastAskVol.put(symbol, askVol);

        if (dbgBook) {
            System.out.println("[BOOK] " + symbol +
                    " bid=" + bid + "(" + bidVol + ")" +
                    " ask=" + ask + "(" + askVol + ")");
        }
    }

    private void sendBookInfo(String symbol) {
        Double bid = lastBid.get(symbol);
        Double ask = lastAsk.get(symbol);
        Double bv = lastBidVol.get(symbol);
        Double av = lastAskVol.get(symbol);

        if (bid == null || ask == null) {
            tg.send("BOOK " + symbol + ": no depth");
            return;
        }

        double usdBid = (bv != null ? bid * bv : 0.0);
        double usdAsk = (av != null ? ask * av : 0.0);

        double spread = ask - bid;
        double mid = (ask + bid) / 2.0;
        double spreadPct = (spread / mid) * 100.0;

        double volSpreadPct = -1;
        double pressurePct = -1;
        if (bv != null && av != null && (bv + av) > 0) {
            volSpreadPct = ((av - bv) / (av + bv)) * 100.0;
            pressurePct = (bv / (bv + av)) * 100.0;
        }

        String usdBidStr = fmtUsd(usdBid);
        String usdAskStr = fmtUsd(usdAsk);
        int width = Math.max(usdBidStr.length(), usdAskStr.length());
        usdBidStr = padLeft(usdBidStr, width);
        usdAskStr = padLeft(usdAskStr, width);

        StringBuilder sb = new StringBuilder();
        sb.append("📘 BOOK ").append(symbol).append("\n");
        sb.append("BID: ").append(fmt(bid))             .append(" (").append(fmtVol(bv)).append(" → ").append(usdBidStr).append(")\n");
        sb.append("ASK: ").append(fmt(ask))             .append(" (").append(fmtVol(av)).append(" → ").append(usdAskStr).append(")\n");
        sb.append("SPREAD: ").append(fmt(spread))
                .append(" (").append(fmt(spreadPct)).append("%)\n");

        sb.append("VOL-SPREAD: ");
        sb.append(volSpreadPct >= 0 ? fmt(volSpreadPct) + "% ASK" : "n/a").append("\n");

        sb.append("PRESSURE: ");
        sb.append(pressurePct >= 0 ? (int)pressurePct + "% BUY" : "n/a");

        tg.send(sb.toString());
    }

    private String fmt(double v) {
        if (v >= 1) return String.format("%.3f", v);
        if (v >= 0.1) return String.format("%.4f", v);
        if (v >= 0.01) return String.format("%.5f", v);
        if (v >= 0.001) return String.format("%.6f", v);
        if (v >= 0.0001) return String.format("%.7f", v);
        return String.format("%.8f", v);
    }

    private String fmtVol(Double v) {
        if (v == null) return "-";
        if (v >= 1000) return String.format("%.1fK", v / 1000.0);
        return String.format("%.3f", v);
    }
    
    private String fmtPer(Double v) {
        if (v >= 1) return String.format("%.3f", v);
        if (v >= 0.1) return String.format("%.3f", v);

        return String.format("%.3f", v);
    }

    private String fmtUsd(double v) {
        if (v >= 1_000_000) return String.format("$%.2fM", v / 1_000_000.0);
        if (v >= 1000) return String.format("$%.1fK", v / 1000.0);
        return String.format("$%.2f", v);
    }

    private String padLeft(String s, int n) {
        return String.format("%" + n + "s", s);
    }
    

    
}
