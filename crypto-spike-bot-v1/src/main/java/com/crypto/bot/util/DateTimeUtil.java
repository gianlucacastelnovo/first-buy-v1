package com.crypto.bot.util;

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
}
