package com.crypto.bot;

import com.crypto.bot.model.Position;

public class Portfolio {
    public double cash = 10000; // iniziale
    public Position openPosition; // per v1 solo una posizione alla volta
    public double realizedPnl = 0;
}
