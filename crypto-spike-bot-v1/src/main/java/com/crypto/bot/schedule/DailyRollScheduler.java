package com.crypto.bot.schedule;

import java.time.*;

public class DailyRollScheduler {

    private LocalDate lastRoll;
    private final String time;   // "00:00"
    private final ZoneId zone;

    public DailyRollScheduler(String time, ZoneId zone) {
        this.time = time;
        this.zone = zone;
        this.lastRoll = LocalDate.now(zone);
    }

    public void tick(Runnable task) {
        LocalDate now = LocalDate.now(zone);
        if (!now.equals(lastRoll)) {
            LocalTime lt = LocalTime.parse(time);
            LocalTime cur = LocalTime.now(zone);

            if (!cur.isBefore(lt)) {
                task.run();
                lastRoll = now;
            }
        }
    }
}
