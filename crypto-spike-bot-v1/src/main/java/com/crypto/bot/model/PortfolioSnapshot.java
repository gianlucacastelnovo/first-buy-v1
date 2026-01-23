package com.crypto.bot.model;

import java.util.HashMap;
import java.util.Map;

public class PortfolioSnapshot {

    // timestamp in ms (UTC)
    public long timestamp;

    // valori principali
    public double cash;         // USD liquidi
    public double unrealized;   // PnL non realizzato
    public double equity;       // equity = cash + unrealized
    public double exposurePct;  // % di exposure = unrealized/equity*100 (o value/equity se vuoi)
    public double closeCount; 
    // posizioni aperte
    public Map<String, Position> open = new HashMap<>();

	public int closedCount;

    public PortfolioSnapshot() {}

    public boolean hasOpen() {
        return open != null && !open.isEmpty();
    }

	@Override
	public String toString() {
		return "PortfolioSnapshot [timestamp=" + timestamp + ", cash=" + cash + ", unrealized=" + unrealized
				+ ", equity=" + equity + ", exposurePct=" + exposurePct + ", closeCount=" + closeCount + ", open="
				+ open + ", closedCount=" + closedCount + "]";
	}


}