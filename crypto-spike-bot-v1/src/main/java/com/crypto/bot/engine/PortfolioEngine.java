package com.crypto.bot.engine;

import java.util.HashMap;
import java.util.Map;

import com.crypto.bot.config.AllocationConfig;
import com.crypto.bot.config.Config;
import com.crypto.bot.config.risk.BotRiskProfile;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.tick.TickHistory;
import com.crypto.bot.ws.TradeEvent;

public class PortfolioEngine {

    public Map<String, Double> getRealizedProfitBySymbol() {
		return realizedProfitBySymbol;
	}

	public void setRealizedProfitBySymbol(Map<String, Double> realizedProfitBySymbol) {
		this.realizedProfitBySymbol = realizedProfitBySymbol;
	}
	Config cfg;
    
    /** Identificativo della simulazione/portfolio corrente */
    public String simulationId;
    /** capitale iniziale */
    public double initialCapital;

    /** liquidità disponibile */
    public double cash;

    /** posizioni aperte e chiuse */
    public Map<String, Position> open = new HashMap<>();
    public Map<String, Position> closed = new HashMap<>();

    /** runtime risk */
    public int riskMode = 0;
    public int riskScore = 0;

    /** market memory per MODE-5 */
    public Map<String, TickHistory> tickHistory = new HashMap<>();

    /** lastPrices aggiornato da handleTrade */
    public Map<String, Double> lastPrices = new HashMap<>();
    public Map<String, Double> realizedProfitBySymbol = new HashMap<>();
    public Map<String, Double> getLastPrices() {
		return lastPrices;
	}

	public void updateLastPrices(Map<String, Double> lastPrices) {
		this.lastPrices = new HashMap<>(lastPrices);
	
	}

	public PortfolioEngine(Config initial) {
        this.cash = initial.portfolio.initial_cash_usd;
        this.cfg=initial;
        this.simulationId=cfg.simulationId;
        this.initialCapital = initial.portfolio.initial_cash_usd;//INIZIALE
    }

    public double computeBuyQty(AllocationConfig a, double price, double equity) {

        switch (a.mode) {

            case "pct":
                double usd = equity * (a.pct / 100.0);
                return usd / price;

            case "fixed":
                return a.fixed_usd / price;

            case "unit":
                return a.fixed_unit;

            default:
                throw new RuntimeException("Unknown allocation mode: " + a.mode);
        }
    }

    public void onBuy(Position p) {

        // 1. scala il cash
        double used = p.qty * p.entryPrice;
        cash -= used;

        // 2. registra la posizione aperta
        open.put(p.symbol, p);

        // 3. opzionale: salva lastPrice iniziale per il mark-to-market
        lastPrices.put(p.symbol, p.entryPrice);

        // 4. chiamiamo compute / risk dopo (non qui)
    }

    public void onSell(String symbol, double price) {

        Position p = open.get(symbol);
        if (p == null) return;  // niente da vendere

        // 1. calcolo realized abs
        double realized = p.qty * (price - p.entryPrice);
//       if( getRealizedProfitBySymbol().get(symbol)!=null)
//          getRealizedProfitBySymbol().put(symbol, realized+getRealizedProfitBySymbol().get(symbol)) ;else getRealizedProfitBySymbol().put(symbol, realized) ;//se ce'gia lo sommo
        
        // 2. aggiorno profitto realizzato cumulativo del simbolo  per teneretraccia performane symbolo
        realizedProfitBySymbol.merge(
                symbol,
                realized,
                Double::sum
        );
        // 2. incasso cash
        double proceeds = p.qty * price;
        cash += proceeds;

        // 3. rimuovo dalla open
        open.remove(symbol);

        // 4. storico closed (opzionale ma utile)
        p.exitPrice = price;
        p.realizedPnl = realized;
        closed.put(symbol, p);

        // 5. aggiorno last price (non necessario ma consistente)
        lastPrices.put(symbol, price);
    }
    
   public String getPorfolioName(){
    	return cfg.simulationId;
    }
   long riskWindow =3600_000; // 1000 * 60 * 60
   public synchronized  void onMarketTick(TradeEvent te) {
	    Position pos = open.get(te.symbol);
	    if (pos != null) {
	        pos.updateCurrentPrice(te.price);
	    }
	    tickHistory
	        .computeIfAbsent(te.symbol, s -> new TickHistory(riskWindow))
	        .addTick(te.price);
	}
   
   /**
    * Indice di rischio del portfolio.
    *
    * Range: -10 (rischio massimo negativo) … +10 (massima condizione positiva)
    *
    * L'interpretazione precisa dipende dal riskMode.
    * Il calcolo viene effettuato tramite calcRisk().
    */

   /**
    * Modalità di calcolo del rischio.
    *
    * Modalità attualmente previste (1…5):
    *   1 = risk basato su performance (pnl)
    *   2 = risk basato su exposure
    *   3 = risk basato su cash drawdown
    *   4 = risk combinato health del portfolio
    *   5 = risk custom/manuale
    *
    * Valori fuori range vengono riportati alla modalità 1.
    */



   /**
    * Calcola il valore del rischio usando riskMode.
    *
    * Da chiamare dopo calc() perché alcune modalità usano campi derivati
    * come pnlPercentage, pnlAbsolute, totalCapital, ecc.
    *
    * Alla fine applica un clamping del valore nel range [-10, +10].
    */
   public void calcRisk() {
     

       switch (riskMode) {
           case 1:
                calcRiskMode1();
               break;
           case 2:
               calcRiskMode2();
               break;
           case 3:
               calcRiskMode3();
               break;
           case 4:
                calcRiskMode4();
               break;
           case 5:
               calcRiskMode5();
               break;
           default:
                calcRiskMode1();
               break;
       }
       clampRiskScore();

   }


   // ---- RISK MODES (placeholder, da definire nel dettaglio) ---- //

   /** Mode 1: risk basato su pnlPercentage o pnlAbsolute */
   private void calcRiskMode1() {

       int p = (int) Math.round(computePnlPercentage());

       switch (p) {
           case -10: riskScore = -10; return;
           case -9:  riskScore = -9;  return;
           case -8:  riskScore = -8;  return;
           case -7:  riskScore = -7;  return;
           case -6:  riskScore = -6;  return;
           case -5:  riskScore = -5;  return;
           case -4:  riskScore = -4;  return;
           case -3:  riskScore = -3;  return;
           case -2:  riskScore = -2;  return;
           case -1:  riskScore = -1;  return;
           case 0:   riskScore = 0;   return;
           case 1:   riskScore = 1;   return;
           case 2:   riskScore = 2;   return;
           case 3:   riskScore = 3;   return;
           case 4:   riskScore = 4;   return;
           case 5:   riskScore = 5;   return;
           case 6:   riskScore = 6;   return;
           case 7:   riskScore = 7;   return;
           case 8:   riskScore = 8;   return;
           case 9:   riskScore = 9;   return;
           case 10:  riskScore = 10;  return;
       }

       // saturazione per valori fuori range
       if (p > 10)  riskScore = 10;
       else if (p < -10) riskScore = -10;
       else riskScore = 0;
   }

   /** Mode 2: risk basato su exposure/positionsValue */
   private void calcRiskMode2() {

       int p = (int) Math.round(computeExposurePct()/ 10.0);

       if (p > 10) p = 10;
       if (p < -10) p = -10;

       switch (p) {
           case -10: riskScore = -10; return;
           case -9:  riskScore = -9;  return;
           case -8:  riskScore = -8;  return;
           case -7:  riskScore = -7;  return;
           case -6:  riskScore = -6;  return;
           case -5:  riskScore = -5;  return;
           case -4:  riskScore = -4;  return;
           case -3:  riskScore = -3;  return;
           case -2:  riskScore = -2;  return;
           case -1:  riskScore = -1;  return;
           case 0:   riskScore = 0;   return;
           case 1:   riskScore = 1;   return;
           case 2:   riskScore = 2;   return;
           case 3:   riskScore = 3;   return;
           case 4:   riskScore = 4;   return;
           case 5:   riskScore = 5;   return;
           case 6:   riskScore = 6;   return;
           case 7:   riskScore = 7;   return;
           case 8:   riskScore = 8;   return;
           case 9:   riskScore = 9;   return;
           case 10:  riskScore = 10;  return;
       }

       riskScore = 0;
   }

   /** Mode 3: risk basato su cash depletion / drawdown  qaunto sto investendo in perc*/
   private void calcRiskMode3() {

       if (initialCapital == 0) {
           riskScore = 0;
           return;
       }

       double cashPct = (cash / initialCapital) * 100.0;
       int p = (int) Math.round((100.0 - cashPct) / 10.0);

       if (p > 10) p = 10;
       if (p < -10) p = -10;

       riskScore = p;
   }
   /** Mode 4: risk combinato (performance + exposure + cash) */
// pesi per mode 4 (combinato)

   private static final double RISK_W1 = 0.5;   // performance
   private static final double RISK_W2 = 0.3;   // exposure
   private static final double RISK_W3 = 0.2;   // cash
   private void calcRiskMode4() {
       // salvo riskScore corrente per non sporcare
       int prev = riskScore;

       // calcolo r1
       calcRiskMode1();
       int r1 = riskScore;

       // rimetto il valore iniziale
       riskScore = prev;

       // calcolo r2
       calcRiskMode2();
       int r2 = riskScore;

       riskScore = prev;

       // calcolo r3
       calcRiskMode3();
       int r3 = riskScore;

       riskScore = prev;
       //PRUDENTE AGGRESSIVO DIFENSIVO TREND
       BotRiskProfile profile = BotRiskProfile.PRUDENTE;

       double weighted =
           profile.W1 * r1 +
           profile.W2 * r2 +
           profile.W3 * r3;

       riskScore = (int) Math.round(weighted);
   }

   /** Mode 5: risk custom/manuale, regolabile esternamente */
   /*
    * TODO MODE 5 (ID: RISK_TREND_VOL_1H_v1)--> per ora trend e volatilià
    *
    * Rischio basato sulla "memoria" del comportamento del titolo nell'ultima ora,
    * combinando trend e volatilità.
    *
    * Formula base (v1):
    *    trendPct = (price_now / price_1h_ago - 1) * 100
    *    volPct   = stddev(prices_1h) [%]
    *
    * Mappatura rischio:
    *    riskScore = round(trendPct) - round(volPct)
    *
    * Interpretazione:
    *    - trend positivo + vol bassa  → rischio basso/positivo
    *    - trend negativo + vol alta   → rischio alto/negativo
    *
    * Range finale:
    *    riskScore ∈ [-10 … +10] (con saturazione)
    *
    * NOTE:
    *    Futuri mapping A/B/C/D/E definiranno la natura del "trend":
    *      A = pnl
    *      B = prezzo
    *      C = posizioni
    *      D = totalCapital
    *      E = custom
    *      v2 → smoothing EMA  v3 → median filter v4 → regime switch v5 → ML probabilistico
    *      
    *      MODE-5 adesso produce valori tipo:

			-8..-10 → market bearish & volatile
			
			-4..-7 → choppy/risk-off
			
			-1..-3 → chop neutro
			
			0..+2 → trend light
			
			+3..+6 → risk-on
			
			+7..+10 → momentum strong
    */
   private void calcRiskMode5() {///TREND

	    // neutral quando flat
	    if (open.isEmpty()) {
	        riskScore = 0;
	        return;
	    }

	    int score = 0;

	    for (var p : open.values()) {
	        TickHistory hist = tickHistory.get(p.symbol);
	        if (hist == null || !hist.valid()) continue;

	        double trend = hist.trendPct();
	        double vol   = hist.volatilityPct();

	        int local = (int)Math.round(trend - vol);

	        score = Math.max(score, local);
	    }

	    riskScore = score;
	}
   private void clampRiskScore() {
	    if (riskScore > 10) riskScore = 10;
	    else if (riskScore < -10) riskScore = -10;
	}
   /***CALCOLO PER SNAPSHOT***/
  
	public Map<String, TickHistory> getTickHistory() {
	    return tickHistory;
	}
	// === VALORI RUNTIME ===
	// cash & initialCapital sono campi del PortfolioEngine
	// open è la mappa simbolo -> position

	/** Calcola il PnL non realizzato sulle posizioni aperte */
	public double computeUnrealized() {
	    double sum = 0.0;
	    for (var p : open.values()) {
	        Double last = lastPrices.get(p.symbol);
	        if (last != null) {
	            sum += p.qty * (last - p.entryPrice);
	        }
	    }
	    return sum;
	}

	/** Valore delle posizioni aperte (qty * prezzo corrente) */
	public double computePositionsValue() {
	    double val = 0.0;
	    for (var p : open.values()) {
	        Double last = lastPrices.get(p.symbol);
	        if (last != null) {
	            val += p.qty * last;
	        }
	    }
	    return val;
	}

	/** Equity = cash + unrealized */
	public double computeEquity() {
	    return cash + computeUnrealized();
	}

	/** Capitale totale = cash + valore posizioni */
	public double computeTotalCapital() {
		double  dd= cash + computePositionsValue();
		if(dd<0)
			return dd;//qualcosa non va
		return dd;
	}

	/** PnL assoluto = totalCapital - initialCapital */
	public double computePnlAbsolute() {
	    return computeTotalCapital() - initialCapital;
	}

	/** PnL percentuale = ((totalCapital / initialCapital) - 1) * 100 */
	public double computePnlPercentage() {
	    if (initialCapital == 0) return 0.0;
	    return ((computeTotalCapital() / initialCapital) - 1.0) * 100.0;
	}

	/** Exposure = positionsValue / equity (spot, equity based) */
	public double computeExposurePct() {
	    double eq = computeEquity();
	    if (eq == 0) return 0.0;
	    return (computePositionsValue() / eq) * 100.0;
	}
}
