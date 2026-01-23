package com.crypto.bot.engine;

import com.crypto.bot.config.SpikeFilterConfig;
import com.crypto.bot.config.SpikeFilterEntry;
import com.crypto.bot.model.SpikeEntry;

import java.time.Instant;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public class SpikeCounter {

    private final Map<String, CounterState> states = new HashMap<>();
    private final SpikeFilterConfig cfg;

    public SpikeCounter(SpikeFilterConfig cfg) {
        this.cfg = cfg;
    }

    public double onSpike(SpikeEntry se) {

        SpikeFilterEntry rule = resolveRule(se.symbol);

        long now = Instant.now().toEpochMilli();
        long cooldownMs = parseDurationMs(rule.cooldown);

        CounterState st = states.computeIfAbsent(se.symbol, k -> new CounterState());

        // reset se è passato cooldown
        if (now - st.lastTs > cooldownMs) {
            st.count = 0;
        }

        st.count += rule.increment;
        st.lastTs = now;

        return st.count;
    }

    private SpikeFilterEntry resolveRule(String symbol) {
        if (cfg == null) return defaultEntry();

        if (cfg.symbolOverrides != null) {
            SpikeFilterEntry se = cfg.symbolOverrides.get(symbol);
            if (se != null) return se;
        }

        if (cfg.defaultRules != null)
            return cfg.defaultRules;

        return defaultEntry();
    }

    private SpikeFilterEntry defaultEntry() {
        SpikeFilterEntry e = new SpikeFilterEntry();
        e.cooldown = "10s";
        e.increment = 1.0;
        return e;
    }

    private long parseDurationMs(String s) {
        if (s == null) return 0;
        if (s.endsWith("ms")) return Long.parseLong(s.replace("ms",""));
        if (s.endsWith("s")) return Long.parseLong(s.replace("s","")) * 1000;
        if (s.endsWith("m")) return Long.parseLong(s.replace("m","")) * 60000;
        return Long.parseLong(s); // fallback ms
    }

    private static class CounterState {
        double count = 0.0;
        long lastTs = 0;
    }
}