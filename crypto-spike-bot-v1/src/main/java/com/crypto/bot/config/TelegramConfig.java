package com.crypto.bot.config;

public class TelegramConfig {
    public boolean enabled;
    public String token;
    public long chat_id;
    public String frequency;  // es: "1h"
    public String report;     // es: "summary"
    public TelegramShowConfig show;
}
