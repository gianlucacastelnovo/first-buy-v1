package com.crypto.bot.model;

import java.util.HashMap;
import java.util.Map;

import com.crypto.bot.config.risk.BotRiskProfile;
import com.crypto.bot.model.tick.TickHistory;

public class PortfolioSnapshot {

    /** Identificativo della simulazione/portfolio corrente */
    public String simulationId;

    /** Timestamp snapshot (ms epoch) */
    public long timestamp;

    /** Capitale iniziale del portfolio alla partenza */
    public double initialCapital;

    /** Liquidità disponibile attuale */
    public double cash;

    /** PnL non realizzato (posizioni aperte) */
    public double unrealized;

    /** Equity = cash + unrealized */
    public double equity;

    /** Valore attuale delle posizioni aperte (qty * lastPrice) */
    public double positionsValue;

    /** Capitale totale = cash + positionsValue */
    public double totalCapital;

    /** PnL assoluto = totalCapital - initialCapital */
    public double pnlAbsolute;

    /** PnL percentuale = ((totalCapital / initialCapital) - 1) * 100 */
    public double pnlPercentage;

    /** Exposure percentuale rispetto all’equity */
    public double exposurePct;

    /** Numero posizioni chiuse */
    public int closedCount;

    public Map<String, Position> open = new HashMap<>();
    public Map<String, Position> closed = new HashMap<>();

	public int riskScore;

    // ---- CALCOLO INTERNO ---- //




}