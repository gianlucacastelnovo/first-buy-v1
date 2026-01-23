package com.crypto.bot;

import com.crypto.bot.config.XlsxConfig;

import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DayFileManager {

    private final XlsxConfig cfg;
    private LocalDate currentDay;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public DayFileManager(XlsxConfig cfg) {
        this.cfg = cfg;
        this.currentDay = LocalDate.now();
    }

    public Path getCurrentFile() {
        Path dir = Paths.get(cfg.directory);
        return dir.resolve(currentDay.format(FMT) + ".xlsx");
    }

    public boolean checkRoll() {
        LocalDate now = LocalDate.now();
        if (!now.equals(currentDay)) {
            currentDay = now;
            return true;
        }
        return false;
    }
}
