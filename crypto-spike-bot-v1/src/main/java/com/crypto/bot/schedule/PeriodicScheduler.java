package com.crypto.bot.schedule;

import java.time.*;
import java.util.function.Consumer;

public class PeriodicScheduler {

    private final Duration period;
    private Instant nextRun;

    public PeriodicScheduler(Duration period) {
        this.period = period;
        this.nextRun = Instant.now().plus(period);
    }

    public void tick(Runnable task) {
        Instant now = Instant.now();
        if (now.isAfter(nextRun)) {
            task.run();
            nextRun = now.plus(period);
        }
    }
}
