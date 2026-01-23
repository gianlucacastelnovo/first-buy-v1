package com.example.sshflussi;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class Utils {

    private static final DateTimeFormatter TS =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                    .withZone(ZoneId.systemDefault());

    private static final DateTimeFormatter SUBJECT_TS =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    .withZone(ZoneId.systemDefault());

    public static String timestamp() {
        return TS.format(java.time.Instant.now());
    }

    public static String subjectTimestamp() {
        return SUBJECT_TS.format(java.time.Instant.now());
    }
}
