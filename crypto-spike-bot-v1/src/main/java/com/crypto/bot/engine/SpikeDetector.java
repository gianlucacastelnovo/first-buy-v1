package com.crypto.bot.engine;

import com.crypto.bot.model.SpikeEntry;

public class SpikeDetector {

    private int spikeCount = 0;
    private double lastDeltaPct = 0;

    public SpikeEntry onDelta(String symbol,
                              double price,
                              double deltaPct,
                              double deltaUSD,
                              double volUSD,
                              double pressure,
                              double spreadPct) {

        if (deltaPct > 0) {
            spikeCount++;
        } else {
            spikeCount = 0;
        }

        SpikeEntry se = new SpikeEntry();
        se.symbol = symbol;
        se.timestamp = System.currentTimeMillis();
        se.price = price;
        se.deltaPct = deltaPct;
        se.deltaUSD = deltaUSD;
        se.volUSD = volUSD;
        se.pressure = pressure;
        se.spreadPct = spreadPct;
        se.spikeCount = spikeCount;

        lastDeltaPct = deltaPct;
        return se;
    }
}
