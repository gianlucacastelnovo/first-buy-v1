package com.example.sshflussi;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

public class FileFilter {

    public static List<FileInfo> filterLastDays(List<FileInfo> input, int days) {
        if (input == null || input.isEmpty()) return input;
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);
        return input.stream()
               .filter(f -> f.modify != null && f.modify.isAfter(cutoff))
               .limit(100)
               .collect(Collectors.toList());
    }
    
    public static List<FileInfo> filterAll(List<FileInfo> input, int days) {
        if (input == null || input.isEmpty()) return input;
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);
        return input.stream()
                .collect(Collectors.toList());
    }
}
