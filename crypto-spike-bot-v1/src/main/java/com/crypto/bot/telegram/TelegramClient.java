package com.crypto.bot.telegram;

import okhttp3.*;
import java.io.File;
import java.util.concurrent.TimeUnit;

public class TelegramClient {
	   private final String token;
	    private final OkHttpClient http;
    public TelegramClient(String token) {
        this.token = token;
        this.http = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    public void sendMarkdown(String msg) {
        RequestBody body = new FormBody.Builder()
                .add("chat_id", String.valueOf(1131730518))
                .add("parse_mode", "MarkdownV2")
                .add("text", sanitizeMarkdown(msg))
                .build();

        Request req = new Request.Builder()
                .url("https://api.telegram.org/bot" + token + "/sendMessage")
                .post(body)
                .build();

        execute(req);
    }

    public void sendDocument(File file, long chatId) {
        RequestBody fileBody = RequestBody.create(file, MediaType.parse("application/octet-stream"));

        MultipartBody body = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", String.valueOf(chatId))
                .addFormDataPart("document", file.getName(), fileBody)
                .build();

        Request req = new Request.Builder()
                .url("https://api.telegram.org/bot" + token + "/sendDocument")
                .post(body)
                .build();

        execute(req);
    }

    private void execute(Request req) {
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                System.err.println("Telegram error: " + resp.code() + " " + resp.message());
            }
        } catch (Exception e) {
            System.err.println("Telegram exception: " + e.getMessage());
        }
    }

    private String sanitizeMarkdown(String s) {
        return s
                .replace("_", "\\_")
                .replace("*", "\\*")
                .replace("`", "\\`")
                .replace("[", "\\[");
    }
}