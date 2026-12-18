package it.firstbuy.config;


//public class BotConfig {
//
//    // Coppia
//    public static final String SYMBOL = "FILUSDC";
//
//    // Quantità simulata
//    public static final double QUANTITY = 5;
//
//    // Prezzo iniziale
//    public static final double START_PRICE = 1.062;
//
//    // Incremento prezzo
//    public static final double DELTA = 0.0001;
//
//    // Numero massimo tentativi (usa Integer.MAX_VALUE per infinito)
//    public static final int MAX_ATTEMPTS = 20;
//
//    // Timeout per ogni tentativo (minuti)
//    public static final long TIMEOUT_MINUTES = 1;
//
//    // Poll prezzo (ms)
//    public static final long PRICE_POLL_MS = 10000;
//    
//
//
//    // true = SIM, false = LIVE
//    public static final boolean SIM_MODE =  false;
//
//	public static final boolean CROSS_MARGIN = false;
//
//	public static final long ORDER_TIMEOUT_MS = 0;
//}


import it.firstbuy.model.TradingMode;

public class BotConfig {

    public String symbol;
    public double startPrice;

    // UNA delle due
    public Double quantity;      // opzionale
    public Double totalPrice;    // opzionale (USDC)

    public long orderTimeoutMs;
    public TradingMode tradingMode;
    public boolean simMode;
	public double price;

    @Override
    public String toString() {
        return "BotConfig{" +
                "symbol='" + symbol + '\'' +
                ", startPrice=" + startPrice +
                ", quantity=" + quantity +
                ", totalPrice=" + totalPrice +
                ", orderTimeoutMs=" + orderTimeoutMs +
                ", tradingMode=" + tradingMode +
                ", simMode=" + simMode +
                '}';
    }
}
