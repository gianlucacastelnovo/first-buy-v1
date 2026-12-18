package it.firstbuy.util;

import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;

public class FileCommandUtil {

    private static final Path BASE =
            Path.of("C:/work/test/try2buy_v1");

    private static final Path PROCESSED =
            BASE.resolve("processed");
    private static final Path ERROR =
            BASE.resolve("error");
    static {
        try {
            Files.createDirectories(PROCESSED);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        try {
            Files.createDirectories(ERROR);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // =====================================================
    // METODI LEGACY (NON TOCCATI)
    // =====================================================

    public static Path compraFile() {
        return BASE.resolve("compra.txt");
    }

    public static Path vendiFile() {
        return BASE.resolve("vendi.txt");
    }

    // =====================================================
    // 🆕 MULTI-FILE SUPPORT
    // =====================================================

    public static List<Path> findBuyFiles() throws Exception {
        return Files.list(BASE)
                .filter(p -> p.getFileName().toString().endsWith("_compra.txt"))
                .collect(Collectors.toList());
    }

    public static List<Path> findSellFiles() throws Exception {
        return Files.list(BASE)
                .filter(p -> p.getFileName().toString().endsWith("_vendi.txt"))
                .collect(Collectors.toList());
    }

    /**
     * Estrae il simbolo dal nome file:
     * DOGEUSDC_compra.txt → DOGEUSDC
     */
    public static String extractSymbol(Path file) {
        String name = file.getFileName().toString();
        return name.substring(0, name.indexOf("_"));
    }

    // =====================================================
    // ARCHIVE (USATA DA MAIN)
    // =====================================================

    public static void archive(
            Path file,
            String symbol,
            String prefix,
            boolean ok) {

        try {
            Path dir = ok?PROCESSED.resolve(symbol):ERROR.resolve(symbol);
            
            Files.createDirectories(dir);

            String original =
                    file.getFileName().toString();

            String name =
                    prefix + "_" +
                    System.currentTimeMillis() +
                    //"_" + (ok ? "OK" : "FAIL") +
                    "_" + original;

            Files.move(
                    file,
                    dir.resolve(name),
                    StandardCopyOption.REPLACE_EXISTING
            );

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}