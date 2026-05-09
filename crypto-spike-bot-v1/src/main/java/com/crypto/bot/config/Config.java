package com.crypto.bot.config;



public class Config {

    public SymbolsConfig symbols;
    public ThresholdsConfig thresholds;
    public WindowsConfig windows;
    public TimingConfig timing;
    public SpikeFilterConfig spikeFilter;
    public DebugConfig debug;
    public TelegramConfig telegram;
    public TradeRulesConfig tradeRules;
    public PortfolioConfig portfolio;
    public RollConfig roll;
    public XlsxConfig xlsx;
	public String simulationId;


    @Override
    public String toString() {
        return "Config{" +
                "symbols=" + symbols +
                ", thresholds=" + thresholds +
                ", windows=" + windows +
                ", timing=" + timing +
                ", spikeFilter=" + spikeFilter +
                ", debug=" + debug +
                ", telegram=" + telegram +
                ", tradeRules=" + tradeRules +
                ", portfolio=" + portfolio +
                ", roll=" + roll +
                ", xlsx=" + xlsx +
                '}';
    }
}
