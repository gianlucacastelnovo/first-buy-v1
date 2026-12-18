package com.crypto.bot.model;

import com.crypto.bot.engine.BuyEngine;
import com.crypto.bot.engine.MarketScanEngine;
import com.crypto.bot.engine.PortfolioEngine;
import com.crypto.bot.engine.SellEngine;
import com.crypto.bot.engine.SpikeCounter;
import com.crypto.bot.engine.SpikeEngine;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.telegram.TelegramClient;
import com.crypto.util.SuggestionFolderUtil;

public class ConfigContainer {
    public ConfigContainer(SpikeEngine spikeEngine, SpikeCounter spikeCounter, TradeSuggestionContext ctx,
			PortfolioEngine portfolio, TelegramClient tgr, TelegramReporter telegram, MarketScanEngine marketScan,
			BuyEngine buy, SellEngine sell) {
		super();
		this.spikeEngine = spikeEngine;
		this.spikeCounter = spikeCounter;
		this.ctx = ctx;
		this.portfolio = portfolio;
		this.tgr = tgr;
		this.telegram = telegram;
		this.marketScan = marketScan;
		this.buy = buy;
		this.sell = sell;
	}
	SpikeEngine spikeEngine ; 
    SpikeCounter spikeCounter ;
    TradeSuggestionContext ctx ;
	PortfolioEngine portfolio ;
    TelegramClient  tgr;
    TelegramReporter telegram;
    MarketScanEngine marketScan ;
    BuyEngine    buy ;
    SellEngine   sell ;
    
    public SpikeEngine getSpikeEngine() {
		return spikeEngine;
	}
	public void setSpikeEngine(SpikeEngine spikeEngine) {
		this.spikeEngine = spikeEngine;
	}
	public SpikeCounter getSpikeCounter() {
		return spikeCounter;
	}
	public void setSpikeCounter(SpikeCounter spikeCounter) {
		this.spikeCounter = spikeCounter;
	}
	public TradeSuggestionContext getCtx() {
		return ctx;
	}
	public void setCtx(TradeSuggestionContext ctx) {
		this.ctx = ctx;
	}
	public PortfolioEngine getPortfolio() {
		return portfolio;
	}
	public void setPortfolio(PortfolioEngine portfolio) {
		this.portfolio = portfolio;
	}
	public TelegramClient getTgr() {
		return tgr;
	}
	public void setTgr(TelegramClient tgr) {
		this.tgr = tgr;
	}
	public TelegramReporter getTelegram() {
		return telegram;
	}
	public void setTelegram(TelegramReporter telegram) {
		this.telegram = telegram;
	}
	public MarketScanEngine getMarketScan() {
		return marketScan;
	}
	public void setMarketScan(MarketScanEngine marketScan) {
		this.marketScan = marketScan;
	}
	public BuyEngine getBuy() {
		return buy;
	}
	public void setBuy(BuyEngine buy) {
		this.buy = buy;
	}
	public SellEngine getSell() {
		return sell;
	}
	public void setSell(SellEngine sell) {
		this.sell = sell;
	}

}
