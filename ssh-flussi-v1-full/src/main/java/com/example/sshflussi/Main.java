package com.example.sshflussi;

public class Main {

    public static void main(String[] args) throws Exception {
        Config cfg = Config.load();
        System.out.println("ssh-flussi-v1 starting...");
        Scheduler.start(cfg);
    }
}
