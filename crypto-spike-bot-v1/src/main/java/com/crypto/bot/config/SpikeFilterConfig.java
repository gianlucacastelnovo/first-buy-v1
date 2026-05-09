package com.crypto.bot.config;

import java.util.Map;

import com.crypto.bot.spike.VerifySpikeCooldown;

/**
 * Configurazione dei filtri spike:
 * - regole di default
 * - override per simbolo (UNI, SOL, BTC, etc)
 * - integrazione con cooldown_mode (filtro cooldown)
 */
public class SpikeFilterConfig {

    /** Regole generiche se non c'è override per symbol */
    public SpikeFilterEntry defaultRules;

    /** Regole specifiche per symbol */
    public Map<String, SpikeFilterEntry> symbolOverrides;

    @Override
    public String toString() {
        return "SpikeFilterConfig{" +
                "defaultRules=" + defaultRules +
                ", symbolOverrides=" + symbolOverrides +
                '}';
    }
    public double resolveDeltaFactor(String symbol) {

        // 1) override per symbol se presente
        if (symbolOverrides != null) {
            SpikeFilterEntry se = symbolOverrides.get(symbol);
            if (se != null && se.deltaFactor != null) {
                return se.deltaFactor;
            }
        }

        // 2) valore di default se presente
        if (defaultRules != null && defaultRules.deltaFactor != null) {
            return defaultRules.deltaFactor;
        }

        // 3) fallback finale (valore stabile usato prima)
        return 1.5;
    }
    /**
     * Risolve la modalità di cooldown da usare per un dato symbol.
     * Ordine:
     *   1. override per symbol
     *   2. default
     *   3. fallback HYBRID (comportamento più stabile senza configurazione)
     */
    public VerifySpikeCooldown.Mode resolveMode(String symbol) {

        // ---- 1) override per symbol (se presente)
        if (symbolOverrides != null) {
            var se = symbolOverrides.get(symbol);
            if (se != null && se.cooldownMode != null) {
                return se.cooldownMode;
            }
        }

        // ---- 2) default mode (se presente)
        if (defaultRules != null && defaultRules.cooldownMode != null) {
            return defaultRules.cooldownMode;
        }

        // ---- 3) fallback → HYBRID
        // HYBRID è sensato in crypto perché combina momentum + pressure
        return VerifySpikeCooldown.Mode.HYBRID;
    }
    
    public SpikeFilterEntry resolveEntry(String symbol) {

        // ---- 1) override per symbol se presente
        if (symbolOverrides != null) {
            SpikeFilterEntry se = symbolOverrides.get(symbol);
            if (se != null) {
                return se;
            }
        }

        // ---- 2) fallback sul default
        if (defaultRules != null) {
            return defaultRules;
        }

        // ---- 3) fallback finale (safe)
        // usato se manca TUTTO nel YAML
        SpikeFilterEntry e = new SpikeFilterEntry();
        e.cooldown = "1s";
        e.increment = 1;
        return e;
    }
}