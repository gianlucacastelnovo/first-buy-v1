package com.crypto.bot.ws;

public class TradeEvent {
    public String symbol;
    public double price;
    public double qty;
    public boolean buyerMaker; // true = seller initiated
    public long ts;

}
