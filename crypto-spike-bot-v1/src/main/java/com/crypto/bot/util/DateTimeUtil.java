package com.crypto.bot.util;

import java.time.Duration;
import java.time.Instant;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class DateTimeUtil {
	public static String fmtTsLocal(long ts) {
	    return Instant.ofEpochMilli(ts)
	            .atZone(ZoneId.systemDefault())
	            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss Z"));
	}

	public static long parseDurationMs(String s) {
	    if (s == null || s.isEmpty()) return 0;
	    s = s.trim().toLowerCase();
	
	    // formati supportati:
	    //  30s  → secondi
	    //  10m  → minuti
	    //  200ms → millisecondi
	    //  1h  → ore
	    if (s.endsWith("ms"))  return Long.parseLong(s.replace("ms",""));
	    if (s.endsWith("s"))   return Long.parseLong(s.replace("s","")) * 1000;
	    if (s.endsWith("m"))   return Long.parseLong(s.replace("m","")) * 60_000;
	    if (s.endsWith("h"))   return Long.parseLong(s.replace("h","")) * 3600_000;
	
	    // fallback ISO8601 Duration (es. PT30S)
	    try {
	        return Duration.parse(s).toMillis();
	    } catch(Exception ex) { }
	
	    throw new IllegalArgumentException("Invalid duration: " + s);
	}
}
