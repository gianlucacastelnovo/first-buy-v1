package com.crypto.util;
import java.io.IOException;
import java.nio.file.*;

public final class SuggestionFolderUtil {

    private SuggestionFolderUtil() {}

    public static void clearSuggestions(String baseDir) {
        Path base = Path.of(baseDir);

        if (!Files.exists(base)) {
            return;
        }

        try (var paths = Files.walk(base)) {
            paths
                .sorted((a, b) -> b.compareTo(a)) // prima file, poi dir
                .filter(p -> !p.equals(base))
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException e) {
//                        throw new RuntimeException(
//                            "Errore cancellando " + p, e
//                        );
                    }
                });

        } catch (IOException e) {
            throw new RuntimeException(
                "Errore pulizia cartella suggerimenti", e
            );
        }
    }
}