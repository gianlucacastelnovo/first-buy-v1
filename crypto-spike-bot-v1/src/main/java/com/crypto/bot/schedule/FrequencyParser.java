package com.crypto.bot.schedule;

import java.time.Duration;

public class FrequencyParser {

    public static Duration parse(String s) {
        if (s.endsWith("h")) {
            int h = Integer.parseInt(s.replace("h", ""));
            return Duration.ofHours(h);
        }
        if (s.endsWith("m")) {
            int m = Integer.parseInt(s.replace("m", ""));
            return Duration.ofMinutes(m);
        }
        if (s.endsWith("s")) {
            int sec = Integer.parseInt(s.replace("s", ""));
            return Duration.ofSeconds(sec);
        }
        return Duration.ofHours(1);
    }
}
