package it.firstbuy.model;

public class TradePosition {

    private final String positionId;
    private final String symbol;

    private final double entryQty;
    private final double entryPrice;
    private final long entryTime;

    private boolean closed;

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

    // =========================
    // GETTERS ESISTENTI
    // =========================

    public String getPositionId() {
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

    public boolean isClosed() {
        return closed;
    }

    // =========================
    // GETTER AGGIUNTO (INTEGRAZIONE)
    // =========================

    public long getEntryTime() {
        return entryTime;
    }

    // =========================
    // LOGICA POSIZIONE
    // =========================

    public void close() {
        this.closed = true;
    }

    /**
     * Calcolo PnL semplice (no fee).
     * Usato dopo SELL FILLED.
     */
    public double calculatePnL(double exitPrice) {
        return (exitPrice - entryPrice) * entryQty;
    }

    // =========================
    // DEBUG / LOG
    // =========================

    @Override
    public String toString() {
        return "TradePosition{" +
                "positionId='" + positionId + '\'' +
                ", symbol='" + symbol + '\'' +
                ", entryQty=" + entryQty +
                ", entryPrice=" + entryPrice +
                ", entryTime=" + entryTime +
                ", closed=" + closed +
                '}';
    }
}