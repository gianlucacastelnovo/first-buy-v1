package it.firstbuy;

public class TradePosition {

    // =====================================================
    // IDENTITÀ
    // =====================================================

    private final String positionId;
    private final String symbol;

    // =====================================================
    // DATI DI APERTURA
    // =====================================================

    private final double entryQty;
    private final double entryPrice;
    private final long entryTime;

    // =====================================================
    // STATO
    // =====================================================

    private boolean closed;

    // =====================================================
    // COSTRUTTORE
    // =====================================================

    public TradePosition(
            String positionId,
            String symbol,
            double entryQty,
            double entryPrice) {

        this.positionId = positionId;
        this.symbol = symbol;
        this.entryQty = entryQty;
        this.entryPrice = entryPrice;
        this.entryTime = System.currentTimeMillis();
        this.closed = false;
    }

    // =====================================================
    // GETTERS
    // =====================================================

    public String getId() {
        return positionId;
    }

    public String getSymbol() {
        return symbol;
    }

    public double getEntryQty() {
        return entryQty;
    }

    public double getEntryPrice() {
        return entryPrice;
    }

    public long getEntryTime() {
        return entryTime;
    }

    public boolean isClosed() {
        return closed;
    }

    // =====================================================
    // LOGICA POSIZIONE
    // =====================================================

    /**
     * Marca la posizione come chiusa.
     * Usata dopo SELL FILLED.
     */
    public void close() {
        this.closed = true;
    }

    // =====================================================
    // UTILITY
    // =====================================================

    /**
     * PnL semplice (no fee).
     */
    public double calculatePnL(double exitPrice) {
        return (exitPrice - entryPrice) * entryQty;
    }

    @Override
    public String toString() {
        return "TradePosition{" +
                "id='" + positionId + '\'' +
                ", symbol='" + symbol + '\'' +
                ", entryQty=" + entryQty +
                ", entryPrice=" + entryPrice +
                ", entryTime=" + entryTime +
                ", closed=" + closed +
                '}';
    }
}