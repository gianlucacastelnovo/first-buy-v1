package com.crypto.bot.chart;

import java.util.concurrent.CountDownLatch;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Top10Application extends Application {

    public static volatile Top10Chart chart;

    public static final CountDownLatch READY =
            new CountDownLatch(1);

    @Override
    public void start(Stage stage) {

        chart = new Top10Chart();

        Scene scene =
                new Scene(
                        chart,
                        1300,
                        750
                );

        stage.setTitle(
                "CRYPTO SPIKE BOT - TOP 10"
        );

        stage.setScene(scene);

        stage.show();

        READY.countDown();
    }

    @Override
    public void stop() {

        chart = null;
    }
}