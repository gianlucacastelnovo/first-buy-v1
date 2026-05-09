package com.crypto.bot.model.tick;

public class Tick {
    public final long ts;
    public final double price;
    public final double qty;
    public final Boolean buyAggressive; // null = non noto

    // costruttore minimal
    public Tick(long ts, double price) {
        this(ts, price, 0.0, null);
    }

    // costruttore esteso
    public Tick(long ts, double price, double qty, Boolean buyAggressive) {
        this.ts = ts;
        this.price = price;
        this.qty = qty;
        this.buyAggressive = buyAggressive;
    }
}
