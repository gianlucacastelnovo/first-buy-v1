package it.firstbuy.model;

import it.firstbuy.binance.SymbolPrecisionService;
import it.firstbuy.util.TradeMathUtil;

public class TradeOrder {

    // =====================================================
    // 1️⃣ INTENTO (IMMUTABILE)
    // =====================================================

    public final String symbol;
    public final Side side;                 // BUY / SELL
    public double price;              // prezzo limite
    public final TradingMode tradingMode;   // SPOT / MARGIN_*
    private final long timeoutMillis;

    // =====================================================
    // 2️⃣ CALCOLATI (BINANCE-COMPLIANT)
    // =====================================================

    public final double quantity;

    // =====================================================
    // 3️⃣ STATO BINANCE (MUTABILE)
    // =====================================================

    private String orderId;
    public OrderStatus status;
    private double executedQty;
    private double avgExecutionPrice;
    private long transactTime;

    // =====================================================
    // 4️⃣ STATO APPLICATIVO (TUO)
    // =====================================================

    private String openingPositionId;
    private String closingPositionId;
    private String notes;
	public long timeoutMs;

    // =====================================================
    // COSTRUTTORI
    // =====================================================

    /**
     * COSTRUTTORE BASE
     * → quantità calcolata da minNotional
     */
    public TradeOrder(
            String symbol,
            Side side,
            double price,
            TradingMode tradingMode,
            long timeoutMillis) {

        this(symbol, side, price, tradingMode, timeoutMillis, null, null);
    }

    /**
     * COSTRUTTORE AVANZATO
     * → quantity O totalPrice
     */
    public TradeOrder(
            String symbol,
            Side side,
            double price,
            TradingMode tradingMode,
            long timeoutMillis,
            Double quantity,
            Double totalPrice) {

        this.symbol = symbol;
        this.side = side;
        this.price = price;
        this.tradingMode = tradingMode;
        this.timeoutMillis = timeoutMillis;

        if (totalPrice != null) {
            this.quantity = calculateQuantityFromTotal(totalPrice);
        } else if (quantity != null) {
            this.quantity = adjustQuantity(quantity);
        } else {
            this.quantity = calculateQuantityFromMinTrade();
        }

        this.status = OrderStatus.NEW;
    }

    // =====================================================
    // CORE LOGIC
    // =====================================================

    public TradeOrder() {
		this.symbol = "";
		this.side = null;
		this.price = 0;
		this.tradingMode = null;
		// TODO Auto-generated constructor stub
		this.timeoutMillis = 0;
		this.quantity = 0;
	}

	/**
     * Min trade (minNotional + stepSize)
     */
    private double calculateQuantityFromMinTrade() {

        String minNotional =
                SymbolPrecisionService.getMinNotional(symbol);

        String stepSize =
                SymbolPrecisionService.getStepSize(symbol);

        return TradeMathUtil.calculateMinQuantity(
                price,
                minNotional,
                stepSize
        );
    }

    /**
     * Total quote → quantità base
     */
    private double calculateQuantityFromTotal(double totalPrice) {

        String stepSize =
                SymbolPrecisionService.getStepSize(symbol);

        double rawQty = totalPrice / price;

        return TradeMathUtil.adjustToStep(rawQty, stepSize);
    }

    /**
     * Quantity esplicita → solo aggiustamento
     */
    private double adjustQuantity(double qty) {

        String stepSize =
                SymbolPrecisionService.getStepSize(symbol);

        return TradeMathUtil.adjustToStep(qty, stepSize);
    }

    // =====================================================
    // UPDATE DA BINANCE
    // =====================================================

    public void updateFromBinance(
            String orderId,
            OrderStatus status,
            double executedQty,
            double avgExecutionPrice,
            long transactTime) {

        this.orderId = orderId;
        this.status = status;
        this.executedQty = executedQty;
        this.avgExecutionPrice = avgExecutionPrice;
        this.transactTime = transactTime;
    }

    // =====================================================
    // HELPERS DI STATO
    // =====================================================

    public boolean isFilled() {
        return status == OrderStatus.FILLED;
    }
    public boolean isCanceled() {
        return status == OrderStatus.CANCELED;
    }
    public boolean isPartial() {
        return status == OrderStatus.PARTIALLY_FILLED;
    }

    public boolean hasExecution() {
        return executedQty > 0;
    }

    // =====================================================
    // GETTERS
    // =====================================================

    public String getSymbol() { return symbol; }
    public Side getSide() { return side; }
    public double getPrice() { return price; }
    public double getQuantity() { return quantity; }
    public TradingMode getTradingMode() { return tradingMode; }
    public long getTimeoutMillis() { return timeoutMillis; }

    public String getOrderId() { return orderId; }
    public OrderStatus getStatus() { return status; }
    public double getExecutedQty() { return executedQty; }
    public double getAvgExecutionPrice() { return avgExecutionPrice; }
    public long getTransactTime() { return transactTime; }

    public String getOpeningPositionId() { return openingPositionId; }
    public String getClosingPositionId() { return closingPositionId; }
    public String getNotes() { return notes; }

    // =====================================================
    // STATO APPLICATIVO
    // =====================================================

    public void setOpeningPositionId(String id) {
        this.openingPositionId = id;
    }

    public void setClosingPositionId(String id) {
        this.closingPositionId = id;
    }

    public void addNote(String note) {
        this.notes = note;
    }
}