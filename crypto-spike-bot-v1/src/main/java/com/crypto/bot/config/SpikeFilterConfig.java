package com.crypto.bot.config;

import java.util.Map;

public class SpikeFilterConfig {

    public SpikeFilterEntry defaultRules;            // default
    public Map<String, SpikeFilterEntry> symbolOverrides; // UNI, SOL, etc.

    @Override
    public String toString() {
        return "SpikeFilterConfig{" +
                "defaultRules=" + defaultRules +
                ", symbolOverrides=" + symbolOverrides +
                '}';
    }
}