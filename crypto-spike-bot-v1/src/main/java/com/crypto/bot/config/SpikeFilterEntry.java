package com.crypto.bot.config;

public class SpikeFilterEntry {

    // es. "10s"
    public String cooldown;

    // incremento del contatore spike (es. 0.2)
    public double increment;

    @Override
    public String toString() {
        return "SpikeFilterEntry{" +
                "cooldown='" + cooldown + '\'' +
                ", increment=" + increment +
                '}';
    }
}