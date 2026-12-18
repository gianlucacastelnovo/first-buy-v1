package com.crypto.bot.engine;

import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Map;

import com.crypto.bot.config.AllocationConfig;
import com.crypto.bot.config.TradeRuleEntry;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.model.TradeSuggestionContext;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.util.DateTimeUtil;
import com.crypto.util.NumberFormatUtil;

public class BuyEngine {

    private final PortfolioEngine portfolio;

    private final Map<String, TradeRuleEntry> rules;
    private final AllocationConfig alloc;
    private final TelegramReporter telegram;
    private final TradeSuggestionContext ctx;
    private double equitySupplier = 0.0;
	 // =========================
	 // SUGGESTION CONSTANTS
	 // =========================
    private volatile boolean compraAbilitato = false;//legge da file per capire sepuo' comprarenel caso di paniche metti   a 0  nel file
    private volatile long ultimaLetturaCompra = 0;

    private static final long COMPRA_CHECK_INTERVAL = 60_000L;
    private static final String COMPRA_FILE = "C:\\work\\test\\try2buy_v1\\flags\\compra.txt";
	 
    public BuyEngine(PortfolioEngine portfolio,         
                     Map<String, TradeRuleEntry> rules,
                     AllocationConfig alloc,
                     TelegramReporter telegram,    TradeSuggestionContext ctx) {

        this.portfolio = portfolio;


        this.rules = rules;
        this.alloc = alloc;
        this.telegram = telegram;
        this.ctx = ctx;
    }

    public PortfolioEngine getPortfolio() {
		return portfolio;
	}

	public void setEquitySupplier(double equity) {
        this.equitySupplier = equity;
    }


    public boolean tryBuy(SpikeEntry se) {
        // Acquisti consentiti solo se compra.txt contiene "1"
        if (!isCompraAbilitato()) {
            return false;
        }
 
    	  double fixedUsd = se.volUSD; // Recuoera da config
    	    double cash = portfolio.cash;

//    	    if ( cash >= fixedUsd ) {
//    	        //System.out.println("BUY {} denied: insufficient cash (have={}, need={})");
//    	        return false;
//    	    }
    	   
    	    
        String symbol = se.symbol;
        if(symbol.contains("BTC") || symbol.contains("ETH")) return false;
        if (portfolio.open.containsKey(symbol)) {
            return false;
        }

        var rule = rules.get(symbol);
        if (rule == null || rule.buy == null) {
        	rule = rules.get("default");
           // return false;
        }

        if (se.spikeCount < rule.buy.spike_count) 
        	return false;
        if (se.volUSD < rule.buy.min_vol_usd)
        	return false;
        if (se.pressure < rule.buy.min_pressure) 
        	return false;
        if (rule.buy.max_spread_pct > 0 && se.spreadPct > rule.buy.max_spread_pct &&se.spreadPct>0)
        	return false;//se.spreadPct<0 non riesco a prenderlo da wsBook TODO

        double price = se.price;
        double equity = equitySupplier;
        double qty = portfolio.computeBuyQty(alloc, price, equity);

        if (qty <= 0) return false;

        long now = System.currentTimeMillis();
        Position p = new Position();
        p.symbol = symbol;
        p.entryPrice = price;
        p.qty = qty;
        p.entryTime = now;

        portfolio.open.put(symbol, p);
        portfolio.onBuy(p);

        // console debug
        System.out.printf(portfolio.getPorfolioName()+
        	    "\u001B[32m[BUY] %s qty=%.2f price=%.8f spike=%.2f vol=%.0f %s\u001B[0m%n",
        	    symbol, qty, price, se.spikeCount, se.volUSD,
        	    DateTimeUtil.fmtTsLocal(now)
        	);
        double stepSize = 0.001;
        qty = adjustQty(qty, stepSize);
        generateBuySuggestion(symbol, price, qty, alloc);
        
        double exitPrice=price*(1+0.008);
        generateSellSuggestion( symbol, exitPrice,qty,"");
        // telegram
        if (telegram != null) {
            telegram.sendBuy(p, se);
        }

        return true;
    }
    
    
    private boolean isCompraAbilitato() {
        long now = System.currentTimeMillis();

        // Leggi il file al massimo una volta ogni minuto
        if (now - ultimaLetturaCompra < COMPRA_CHECK_INTERVAL) {
            return compraAbilitato;
        }

        ultimaLetturaCompra = now;

        Path path = Paths.get(COMPRA_FILE);

        // Se il file non esiste -> acquisti disabilitati
        if (!Files.exists(path)) {
            compraAbilitato = false;
            return false;
        }

        try {
            String contenuto = Files.readString(path).trim();

            if ("1".equals(contenuto)) {
                compraAbilitato = true;
            } else {
                // Qualsiasi valore diverso da 1 = niente acquisti
                compraAbilitato = false;
            }

        } catch (Exception e) {
            // In caso di errore, per sicurezza NON comprare
            compraAbilitato = false;

            System.err.println(
                "[BUY] Errore nella lettura di " + COMPRA_FILE + ": "
                + e.getMessage()
            );
        }

        return compraAbilitato;
    }
    public static double adjustQty(double qty, double step) {
        return Math.floor(qty / step) * step;
    }
    
    private void generateBuySuggestion(
            String symbol,
            double price,
            double computedQty,          // qty calcolata dal portfolio
            AllocationConfig allocation
    ) {

        try {
            Path dir = Path.of(
            		ctx.suggestionBaseDir,
                    ""//ctx.simulationId  
            );
            Files.createDirectories(dir);

            String sizePart;
            StringBuilder sb = new StringBuilder(); 
            price= price-0.001*price;
            sb.append("""
            	    # =====================================
            	    # SUGGESTION (VIRTUAL POSITION)
            	    # simulationId=%s
            	    # generatedBy=CryptoSpikeBot
            	    # allocationMode=%s
            	    # =====================================

            	    SYMBOL=%s
            	    START_PRICE=%s
            	    """.formatted(
            	        ctx.simulationId,
            	        alloc.mode,
            	        symbol,
            	        NumberFormatUtil.fmt(price)
            	));

            // =========================
            // ALLOCATION MODE
            // =========================
            switch (allocation.mode) {

                case "fixed" -> {
                    sizePart = String.valueOf((int) allocation.fixed_usd);
                    sb.append("TOTAL_PRICE=").append(allocation.fixed_usd).append("\n");
                }

                case "unit" -> {
                    sizePart = String.format("%.0f", allocation.fixed_unit);
                    sb.append(String.format(
                            "QUANTITY=%.8f%n",
                            allocation.fixed_unit
                    ));
                }

                default -> {
                    // pct NON supportato qui (serve equity reale)
                    System.out.println(
                            "Allocation mode non supportata per suggestion: "
                            + allocation.mode
                    );
                    return;
                }
            }

            sb.append("""
                TIMEOUT_SECONDS=%s
                TRADING_MODE=%s
                SIM_MODE=%s
                """.formatted(ctx.timeoutSeconds,
                    ctx.tradingMode,
                    ctx.simMode
            ));

            String fileName = String.format(
                    "%s_%s_%.4f_%s_compra.txt",   
                    symbol,
                    ctx.simulationId,             
                    price,
                    sizePart
            );

            Path file = dir.resolve(fileName);

            Files.writeString(
                    file,
                    sb.toString(),
                    StandardOpenOption.CREATE_NEW
            );

        } catch (FileAlreadyExistsException e) {

            System.out.println(
                    "Suggestion già esistente: " + symbol + " @ " + price
            );

        } catch (Exception e) {

            System.err.println(
                    "Errore creazione file suggerimento: " + e.getMessage()
            );
        }
    }
    
    //UGUALE INSELL ENGINE 
    void generateSellSuggestion(
            String symbol,
            double price,
            double qty,String pref
    ) {

        try {
            Path dir = Path.of(
            		ctx.suggestionBaseDir,
            		  ""+pref//ctx.simulationId 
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
               e.printStackTrace();
            System.err.println(
                    "Errore creazione file sell suggestion: " +
                    e.getMessage()
            );
        }
    }
}