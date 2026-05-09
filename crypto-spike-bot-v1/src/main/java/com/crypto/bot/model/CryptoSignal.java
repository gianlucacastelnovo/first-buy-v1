package com.crypto.bot.model;

public record CryptoSignal(
	    String symbol,
	    double trendPct,
	    double volatilityPct,
	    int score
	) {}