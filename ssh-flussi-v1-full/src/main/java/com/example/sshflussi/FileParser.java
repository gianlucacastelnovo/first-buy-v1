package com.example.sshflussi;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class FileParser {

    public static FileInfo parse(String raw) {
        if (raw == null || raw.isBlank()) return null;

        // expected: name|size|modify|create
        String[] p = raw.split("\\|");
        if (p.length < 4) return null;

        FileInfo f = new FileInfo();
        f.name = p[0].trim();
        try {
            f.size = Long.parseLong(p[1].trim());
        } catch (Exception e) {
            f.size = 0;
        }

        // normalize spaces into ISO-ish format
        try {
            f.modify = parseStat(p[2]);
        } catch (DateTimeParseException e) {
            f.modify = null;
        }

        try {
        	   f.modify = parseStat(p[3]);
        } catch (DateTimeParseException e) {
            f.create = null;
        }

        return f;
    }
    
    private static final DateTimeFormatter STAT_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.nnnnnnnnn Z");

    private static Instant parseStat(String s) {
        try {
            return ZonedDateTime.parse(s.trim(), STAT_FMT).toInstant();
        } catch (Exception e) {
            return null;
        }
    }
}
