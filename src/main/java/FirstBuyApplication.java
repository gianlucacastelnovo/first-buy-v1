

import it.firstbuy.okx.OkxClientLive;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class FirstBuyApplication {

    private static final Path ACTION_FOLDER =
            Path.of(
                    "C:\\work\\test\\try2buy_v1\\suggerimenti\\okx\\action"
            );

    public static void main(
            String[] args) {

        System.out.println(
                "=========================================="
        );

        System.out.println(
                "          FIRST-BUY-V1 START"
        );

        System.out.println(
                "=========================================="
        );

        /*
         * Client OKX.
         */
        OkxClientLive okxClient =
                new OkxClientLive();

        /*
         * Service BUY.
         */
        BuyService buyService =
                new BuyService(
                        okxClient
                );

        /*
         * Folder watcher.
         */
        BuyFolderWatcher watcher =
                new BuyFolderWatcher(
                        ACTION_FOLDER,
                        buyService
                );

        /*
         * Loop ogni minuto.
         */
        while (true) {

            try {

                System.out.println(
                        "["
                                + LocalDateTime.now()
                                + "] Scan action..."
                );

                watcher.scan();

                Thread.sleep(
                        60_000L
                );

            } catch (InterruptedException e) {

                Thread.currentThread()
                        .interrupt();

                System.out.println(
                        "FIRST-BUY-V1 STOP"
                );

                break;

            } catch (Exception e) {

                System.err.println(
                        "Errore principale: "
                                + e.getMessage()
                );
            }
        }
    }
}