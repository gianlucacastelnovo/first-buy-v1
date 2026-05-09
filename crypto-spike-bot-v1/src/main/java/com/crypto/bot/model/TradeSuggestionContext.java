
package com.crypto.bot.model;
public class TradeSuggestionContext {

    public final String suggestionBaseDir;
    public final String simulationId;
    public final String tradingMode;   // SPOT | MARGIN_CROSS
    public final boolean simMode;
	public Object timeoutSeconds=60;

    public TradeSuggestionContext(
            String suggestionBaseDir,
            String simulationId,
            String tradingMode,
            boolean simMode
    ) {
        this.suggestionBaseDir = suggestionBaseDir;
        this.simulationId = simulationId;
        this.tradingMode = tradingMode;
        this.simMode = simMode;
    }
}