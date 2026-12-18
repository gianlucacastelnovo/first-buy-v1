package com.crypto.bot.telegram;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Telegram plain-text client
 * - send(String text)
 * - no markdown/html
 * - small retry backoff
 */
public class TelegramClient {

    private final String token;
    private final String chatId;

    public TelegramClient(String token, String chatId) {
        this.token = token;
        this.chatId = chatId;
    }

    public void send(String text) {
        if (text == null || text.isEmpty()) return;
        sendInternal(text, 0);
    }

    private synchronized void sendInternal(String text, int attempt) {
        try {
            String api = "https://api.telegram.org/bot" + token + "/sendMessage";
            String data = "chat_id=" + chatId +
                          "&text=" + URLEncoder.encode(text, StandardCharsets.UTF_8);

            byte[] payload = data.getBytes(StandardCharsets.UTF_8);

            URL url = new URL(api);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setReadTimeout(3000);
            conn.setConnectTimeout(3000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type",
                    "application/x-www-form-urlencoded; charset=UTF-8");
            conn.setRequestProperty("Content-Length", String.valueOf(payload.length));

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                System.err.println("[TG] sendMessage failed: HTTP " + code);
            }

        } catch (Exception e) {e.printStackTrace();
            if (attempt < 2) {
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException ignored) {}
                sendInternal(text, attempt + 1);
            } else {
                System.err.println("[TG] Error: " + e.getMessage());
            }
        }
    }

    /**
     * send multi-line in 1 message
     */
    public void sendLines(String... lines) {
        if (lines == null || lines.length == 0) return;
        StringBuilder sb = new StringBuilder();
        for (String s : lines) {
            if (s != null && !s.isEmpty()) sb.append(s).append("\n");
        }
        send(sb.toString().trim());
    }
}
