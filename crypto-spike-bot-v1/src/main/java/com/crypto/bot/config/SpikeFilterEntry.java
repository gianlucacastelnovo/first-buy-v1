package com.crypto.bot.config;

import com.crypto.bot.spike.VerifySpikeCooldown;

/**
 * Entry di configurazione per filtri spike.
 * Deriva da YAML e viene risolta per:
 *  - default
 *  - override per symbol
 *
 * Parametri principali:
 *   cooldown       → finestra temporale (es: "5s")
 *   increment      → incremento cluster (es: 1)
 *   minPressure    → filtro forza (es: 60%)
 *   minVolUsd      → filtro volume (es: 1000$)
 *   maxSpreadPct   → filtro spread (es: 0.2%)
 *
 * Estensioni recenti:
 *   cooldownMode   → strategia comportamento cooldown (STRICT, MOMENTUM, PRESSURE, HYBRID)
 */
public class SpikeFilterEntry {

    /** Cooldown temporale raw come stringa YAML (es: "10s", "5s") */
    public String cooldown;

    /** Incremento discreto per spikeCount (tipicamente 1) */
    public Integer increment;

    /** Filtri spike → utilizzati dal BuyEngine / SpikeEngine */
    public Double minPressure;   // esempio: 60.0 (%)
    public Double minVolUsd;     // esempio: 1000.0 (USD)
    public Double maxSpreadPct;  // esempio: 0.2 (%)
    public Double deltaFactor; // es: 1.5
    /** Strategia di gestione cooldown */
    public VerifySpikeCooldown.Mode cooldownMode;

    @Override
    public String toString() {
        return "SpikeFilterEntry{" +
                "cooldown='" + cooldown + '\'' +
                ", increment=" + increment +
                ", minPressure=" + minPressure +
                ", minVolUsd=" + minVolUsd +
                ", maxSpreadPct=" + maxSpreadPct +
                ", cooldownMode=" + cooldownMode +
                '}';
    }
}