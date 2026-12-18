package com.crypto.bot;

public class SimulationResult {

    private String simulationId;

    private double pnlUsd;
    private double pnlPct;

    private int tradeCount;
    private int winningTrades;
    private int losingTrades;

    private double winRate;
    private double profitFactor;

    private double maxDrawdownUsd;
    private double maxDrawdownPct;

    private double initialCapital;
    private double finalCapital;

    private double totalInvestment;
    private double maxExposure;

    private long startTime;
    private long endTime;


    // =========================
    // COSTRUTTORE
    // =========================

    public SimulationResult() {
    }


    // =========================
    // GETTERS / SETTERS
    // =========================

    public String getSimulationId() {
        return simulationId;
    }

    public void setSimulationId(String simulationId) {
        this.simulationId = simulationId;
    }


    public double getPnlUsd() {
        return pnlUsd;
    }

    public void setPnlUsd(double pnlUsd) {
        this.pnlUsd = pnlUsd;
    }


    public double getPnlPct() {
        return pnlPct;
    }

    public void setPnlPct(double pnlPct) {
        this.pnlPct = pnlPct;
    }


    public int getTradeCount() {
        return tradeCount;
    }

    public void setTradeCount(int tradeCount) {
        this.tradeCount = tradeCount;
    }


    public int getWinningTrades() {
        return winningTrades;
    }

    public void setWinningTrades(int winningTrades) {
        this.winningTrades = winningTrades;
    }


    public int getLosingTrades() {
        return losingTrades;
    }

    public void setLosingTrades(int losingTrades) {
        this.losingTrades = losingTrades;
    }


    public double getWinRate() {
        return winRate;
    }

    public void setWinRate(double winRate) {
        this.winRate = winRate;
    }


    public double getProfitFactor() {
        return profitFactor;
    }

    public void setProfitFactor(double profitFactor) {
        this.profitFactor = profitFactor;
    }


    public double getMaxDrawdownUsd() {
        return maxDrawdownUsd;
    }

    public void setMaxDrawdownUsd(double maxDrawdownUsd) {
        this.maxDrawdownUsd = maxDrawdownUsd;
    }


    public double getMaxDrawdownPct() {
        return maxDrawdownPct;
    }

    public void setMaxDrawdownPct(double maxDrawdownPct) {
        this.maxDrawdownPct = maxDrawdownPct;
    }


    public double getInitialCapital() {
        return initialCapital;
    }

    public void setInitialCapital(double initialCapital) {
        this.initialCapital = initialCapital;
    }


    public double getFinalCapital() {
        return finalCapital;
    }

    public void setFinalCapital(double finalCapital) {
        this.finalCapital = finalCapital;
    }


    public double getTotalInvestment() {
        return totalInvestment;
    }

    public void setTotalInvestment(double totalInvestment) {
        this.totalInvestment = totalInvestment;
    }


    public double getMaxExposure() {
        return maxExposure;
    }

    public void setMaxExposure(double maxExposure) {
        this.maxExposure = maxExposure;
    }


    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }


    public long getEndTime() {
        return endTime;
    }

    public void setEndTime(long endTime) {
        this.endTime = endTime;
    }


    // =========================
    // UTILITY
    // =========================

    @Override
    public String toString() {

        return String.format(
            "%s | PNL: %.2f USD (%.2f%%) | Trades: %d | WinRate: %.2f%% | DD: %.2f%%",
            simulationId,
            pnlUsd,
            pnlPct,
            tradeCount,
            winRate,
            maxDrawdownPct
        );
    }
}