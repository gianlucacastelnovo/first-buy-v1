

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.ObjectMapper;

import it.firstbuy.model.BuyMode;
import it.firstbuy.model.BuyRequestDto;

public class BuyFolderWatcher {

    private final Path folder;

    private final ObjectMapper objectMapper;

    private final BuyService buyService;

    public BuyFolderWatcher(
            Path folder,
            BuyService buyService) {

        this.folder = folder;
        this.buyService = buyService;

        this.objectMapper =
                new ObjectMapper();
    }

    public void scan() {

        try {

            Files.createDirectories(
                    folder
            );

        } catch (IOException e) {

            System.err.println(
                    "Errore creazione cartella: "
                            + e.getMessage()
            );

            return;
        }

        try (Stream<Path> files =
                     Files.list(folder)) {

            files
                    .filter(Files::isRegularFile)
                    .filter(path ->
                            path.toString()
                                    .toLowerCase()
                                    .endsWith(".json")
                    )
                    .forEach(
                            this::processFile
                    );

        } catch (IOException e) {

            System.err.println(
                    "Errore lettura cartella: "
                            + e.getMessage()
            );
        }
    }

    private void processFile(
            Path file) {

        System.out.println();
        System.out.println(
                "JSON trovato: "
                        + file.getFileName()
        );

        try {

            BuyRequestDto request =
                    objectMapper.readValue(
                            file.toFile(),
                            BuyRequestDto.class
                    );

            validate(request);

            /*
             * QUI avviene l'ordine vero.
             *
             * Se OKX rifiuta o non esegue:
             * viene lanciata eccezione.
             *
             * In quel caso NON arriviamo a markProcessed().
             */
            buyService.execute(request);

            /*
             * Solo successo reale.
             */
            markProcessed(file);

        } catch (Exception e) {

            System.err.println(
                    "ERRORE elaborazione "
                            + file.getFileName()
                            + ": "
                            + e.getMessage()
            );

            System.err.println(
                    "Il file rimane nella cartella action."
            );
        }
    }

    private void validate(
            BuyRequestDto request) {

        if (request.crypto() == null
                || request.crypto().isBlank()) {

            throw new IllegalArgumentException(
                    "crypto mancante"
            );
        }

        if (request.symbol() == null
                || request.symbol().isBlank()) {

            throw new IllegalArgumentException(
                    "symbol mancante"
            );
        }

        if (request.side() == null) {

            throw new IllegalArgumentException(
                    "side mancante"
            );
        }

        if (request.action() == null) {

            throw new IllegalArgumentException(
                    "action mancante"
            );
        }

        if (request.mode() == null) {

            throw new IllegalArgumentException(
                    "mode mancante"
            );
        }

        if (request.amountUsdc() == null
                || request.amountUsdc().signum() <= 0) {

            throw new IllegalArgumentException(
                    "amountUsdc non valido"
            );
        }

        if (request.price() == null
                || request.price().signum() < 0) {

            throw new IllegalArgumentException(
                    "price non valido"
            );
        }

        if (request.clientOrderId() == null
                || request.clientOrderId().isBlank()) {

            throw new IllegalArgumentException(
                    "clientOrderId mancante"
            );
        }

        if (request.mode() == BuyMode.MARGIN) {

            if (request.leverage() == null
                    || request.leverage().signum() <= 0) {

                throw new IllegalArgumentException(
                        "leverage obbligatoria per MARGIN"
                );
            }
        }
    }

    private void markProcessed(
            Path file) {

        try {

            Path executedFolder =
                    folder.resolve(
                            "ESEGUITI"
                    );

            Files.createDirectories(
                    executedFolder
            );

            String originalName =
                    file.getFileName()
                            .toString();

            int dotIndex =
                    originalName.lastIndexOf('.');

            String name;

            String extension;

            if (dotIndex > 0) {

                name =
                        originalName.substring(
                                0,
                                dotIndex
                        );

                extension =
                        originalName.substring(
                                dotIndex
                        );

            } else {

                name = originalName;
                extension = "";
            }

            String timestamp =
                    LocalDateTime.now()
                            .format(
                                    DateTimeFormatter.ofPattern(
                                            "yyyyMMdd_HHmmss"
                                    )
                            );

            Path destination =
                    executedFolder.resolve(
                            name
                                    + "_"
                                    + timestamp
                                    + extension
                    );

            Files.move(
                    file,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            System.out.println(
                    "OK -> spostato in ESEGUITI: "
                            + destination.getFileName()
            );

        } catch (IOException e) {

            System.err.println(
                    "Errore spostamento file: "
                            + e.getMessage()
            );
        }
    }
}