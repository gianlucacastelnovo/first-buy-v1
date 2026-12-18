package it.firstbuy.okx;

import it.firstbuy.config.BotConfigLoader;

import java.nio.file.Path;
import java.util.Map;

public class OkxCredentials {

    private final String apiKey;
    private final String secretKey;
    private final String passphrase;

    public OkxCredentials(
            String apiKey,
            String secretKey,
            String passphrase) {

        this.apiKey = apiKey;
        this.secretKey = secretKey;
        this.passphrase = passphrase;
    }

    public static OkxCredentials load() {

        Map<String, String> keys =
                BotConfigLoader.loadKeyValueFile(
                        Path.of("C:/work/test/try2buy_v1/okx.keys")
                );

        String apiKey = keys.get("API_KEY");
        String secretKey =keys.get("SECRET_KEY");
        String passphrase = keys.get("PASSPHRASE");
        System.out.println("OKX CONFIG CHECK");
        System.out.println("API_KEY presente : " +
                (apiKey != null && !apiKey.isBlank()));
        System.out.println("API_KEY lunghezza: " +
                (apiKey == null ? 0 : apiKey.trim().length()));
        System.out.println("SECRET presente  : " +
                (secretKey != null && !secretKey.isBlank()));
        System.out.println("PASSPHRASE presente: " +
                (passphrase != null && !passphrase.isBlank()));
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("API_KEY mancante");
        }

        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("SECRET_KEY mancante");
        }

        if (passphrase == null || passphrase.isBlank()) {
            throw new IllegalStateException("PASSPHRASE mancante");
        }

        return new OkxCredentials(
                apiKey.trim(),
                secretKey.trim(),
                passphrase.trim()
        );
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public String getPassphrase() {
        return passphrase;
    }
}