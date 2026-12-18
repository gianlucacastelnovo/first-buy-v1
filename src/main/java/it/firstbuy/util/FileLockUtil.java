package it.firstbuy.util;

import java.nio.file.Files;
import java.nio.file.Path;

public class FileLockUtil {

    /**
     * Prova a creare il lock file.
     * @return true se lock acquisito, false se già lockato
     */
    public static boolean tryLock(Path file) {

        try {
            Path lock = Path.of(file.toString() + ".lock");

            if (Files.exists(lock)) {
                return false;
            }

            Files.createFile(lock);
            return true;

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Rilascia il lock file.
     */
    public static void unlock(Path file) {
        try {
            Path lock = Path.of(file.toString() + ".lock");
            Files.deleteIfExists(lock);
        } catch (Exception ignored) {
        }
    }
}