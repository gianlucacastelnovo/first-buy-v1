package com.crypto.bot.engine;

import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;

import com.crypto.bot.config.TradeRuleEntry;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.model.TradeClosed;
import com.crypto.bot.model.TradeSuggestionContext;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.report.XlsxWriter;
import com.crypto.util.NumberFormatUtil;

public class SellEngine {

    private final PortfolioEngine portfolio;

    private final Map<String, TradeRuleEntry> rules;
    private final List<TradeClosed> closed;
    private final TelegramReporter telegram;
    private final XlsxWriter xlsx;

	    private final TradeSuggestionContext ctx;
    public SellEngine(PortfolioEngine portfolio,
              
                      Map<String, TradeRuleEntry> rules,
                      List<TradeClosed> closed,
                      TelegramReporter telegram,
                      XlsxWriter xlsx,TradeSuggestionContext ctx) {

        this.portfolio = portfolio;

        this.rules = rules;
        this.closed = closed;
        this.telegram = telegram;
        this.xlsx = xlsx;this.ctx=ctx;
    }

    public boolean trySell(String symbol, double lastPrice, double spikeCount, SpikeEntry se) {
    
        Position p =  portfolio.open.get(symbol);
        if (p == null) return false;

        TradeRuleEntry rule = rules.get(symbol);
        if (rule == null || rule.sell == null)
        	rule = rules.get("default");
        
        if (rule == null || rule.sell == null) 
        	return false;

        double entry = p.entryPrice;
        double delta = (lastPrice - entry) / entry * 100.0;
        se.timestamp=portfolio.open.get(se.symbol).entryTime;
 
//    	if (spikeCount >= 2 && delta < -0.2 && se.dir.equals(Direction.SELL)&& se.pressure<50) {//se ho aapen comprato comincia a calare con inversion DIRECTION
//    	      close(symbol, lastPrice, delta, "MX"); // MX = Momentum Exhaustion
//    	    return true;
//    	}
        if (delta >= rule.sell.take_profit_pct) {
              close(symbol, lastPrice, delta, "TP");
            return true;
        }

        if (delta <= -rule.sell.stop_loss_pct) {
              close(symbol, lastPrice, delta, "SL");
            return true;
        }
        
// 	   if(System.currentTimeMillis()-se.timestamp>600_000 && delta >=0.5)// dopo mezzor achiudo
// 	   {    close(symbol, lastPrice, delta, "SC"); // MX = Momentum Exhaustion
//	      return true;
//	    }
	   if(System.currentTimeMillis()-se.timestamp>120_000 )//&& delta <=0.5 dopo mezzor achiudo
 	   {    close(symbol, lastPrice, delta, "SC"); // MX = Momentum Exhaustion
	      return true;
	    }
        return false;
    }
    
    public static double adjustQty(double qty, double step) {
        return Math.floor(qty / step) * step;
    }
    
    void generateSellSuggestion(
            String symbol,
            double price,
            double qty,String pref
    ) {

        try {
            Path dir = Path.of(
            		ctx.suggestionBaseDir,
            		  "sell"+pref//ctx.simulationId 
            		);
            Files.createDirectories(dir);


            String fileName = String.format(
            		 "%s_%s_%.4f_%.0f_vendi.txt",   
                    symbol,
                    ctx.simulationId,           
                    price,
                    qty
            );
            Path file = dir.resolve(fileName);

            String content = """
            	    # =====================================
            	    # SUGGESTION (VIRTUAL CLOSE)
            	    # simulationId=%s
            	    # generatedBy=CryptoSpikeBot
            	    # =====================================

            	    SYMBOL=%s
            	    START_PRICE=%s
            	    QUANTITY=%s
            	    TIMEOUT_SECONDS=%d
            	    TRADING_MODE=%s
            	    SIM_MODE=%s
            	    """.formatted(
            	        ctx.simulationId,
            	        symbol,
            	        NumberFormatUtil.fmt(price)+"", NumberFormatUtil.fmtQty(qty)+"",
            	        ctx.timeoutSeconds,
            	        ctx.tradingMode,
            	        ctx.simMode
            	);

            Files.writeString(
                    file,
                    content,
                    StandardOpenOption.CREATE_NEW
            );

        } catch (FileAlreadyExistsException e) {

            System.out.println(
                    "Sell suggestion già esistente: " +
                    symbol + " @ " + price
            );

        } catch (Exception e) {

            System.err.println(
                    "Errore creazione file sell suggestion: " +
                    e.getMessage()
            );
        }
    }
    private void close(String symbol, double price, double delta, String reason) {

        Position p = portfolio.open.remove(symbol);
        if (p == null) return;

        long now = System.currentTimeMillis();

        double entry = p.entryPrice;
        double qty   = p.qty;

        // --- PnL spot
        double pnl = (price - entry) * qty;

        // --- Cash settlement: reintegra liquidità
        double cashIn = qty * price;
        portfolio.cash += cashIn;

        // --- Eventuale callback portfolio per tracking / metrics
        if (portfolio != null) {
            portfolio.onSell(symbol, price); // se la usi per bookkeeping
        }

        // --- Costruisci record di trade chiuso
        TradeClosed c = new TradeClosed();
        c.symbol     = symbol;
        c.entryPrice = entry;
        c.exitPrice  = price;
        c.qty        = qty;
        c.pnl        = pnl;
        c.timestamp  = now;
        c.reason     = reason;

        closed.add(c);

        // ---- D1: console
        System.out.printf(
            "\u001B[36m[CLOSE] %s %s qty=%.4f entry=%.4f exit=%.4f pnl=%.2f delta=%.2f%% cashIn=%.2f cashAfter=%.2f\u001B[0m%n",
            reason, symbol, c.qty, c.entryPrice, c.exitPrice, c.pnl, delta, cashIn, portfolio.cash
        );
        double stepSize = 0.001;
        double qtyArro = adjustQty(c.qty, stepSize);

        generateSellSuggestion( symbol, c.exitPrice,qtyArro,"_sell");
        // ---- D2: telegram
        if (telegram != null) {
            telegram.sendClose(c, delta);
        }

        // ---- D3: xlsx append
        if (xlsx != null) {
            xlsx.appendClosed(c);
        }
    }
}