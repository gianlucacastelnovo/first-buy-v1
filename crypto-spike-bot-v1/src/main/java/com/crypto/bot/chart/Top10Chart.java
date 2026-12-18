package com.crypto.bot.chart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.crypto.bot.model.PortfolioSnapshot;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class Top10Chart extends BorderPane {

    private final CategoryAxis xAxis = new CategoryAxis();
    private final NumberAxis yAxis = new NumberAxis();

    private final LineChart<String, Number> chart =
            new LineChart<>(xAxis, yAxis);

    /*
     * Una serie per SIM.
     * NON viene eliminata quando la SIM esce dalla Top 10.
     */
    private final Map<String, XYChart.Series<String, Number>> series =
            new HashMap<>();

    /*
     * Colore assegnato definitivamente alla SIM.
     */
    private final Map<String, String> simColors =
            new HashMap<>();

    /*
     * Pannello della Top 10 attuale.
     */
    private final VBox top10Box = new VBox(6);

    private int snapshotNumber = 0;

    /*
     * 10 famiglie x 10 sfumature = 100 colori.
     *
     * SIM 1-10   -> verdi
     * SIM 11-20  -> blu
     * SIM 21-30  -> viola
     * SIM 31-40  -> arancio
     * SIM 41-50  -> rosso
     * SIM 51-60  -> turchese
     * SIM 61-70  -> giallo
     * SIM 71-80  -> magenta
     * SIM 81-90  -> teal
     * SIM 91-100 -> indaco
     */
    private static final double[] HUES = {
            140,  // verde
            215,  // blu
            275,  // viola
             30,  // arancio
              0,  // rosso
            185,  // turchese
             52,  // giallo
            320,  // magenta
            165,  // teal
            245   // indaco
    };

    public Top10Chart() {

        setPadding(new Insets(10));

        xAxis.setLabel("Ora");
        yAxis.setLabel("PNL");

        chart.setTitle("Andamento PNL - Top 10");
        chart.setAnimated(false);
        chart.setCreateSymbols(false);

        /*
         * IMPORTANTE:
         * niente legenda JavaFX standard.
         *
         * Altrimenti accumulerebbe tutte le SIM
         * che sono entrate almeno una volta nella Top 10.
         */
        chart.setLegendVisible(false);

        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);

        setCenter(chart);

        VBox rightPanel = createTop10Panel();

        setRight(rightPanel);

        BorderPane.setMargin(
                rightPanel,
                new Insets(10, 0, 10, 15)
        );
    }

    private VBox createTop10Panel() {

        Label title = new Label("TOP 10 ATTUALE");

        title.setStyle(
                "-fx-font-size: 18px;" +
                "-fx-font-weight: bold;"
        );

        top10Box.setPadding(new Insets(5));

        ScrollPane scroll = new ScrollPane(top10Box);

        scroll.setFitToWidth(true);
        scroll.setPrefWidth(250);
        scroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        VBox box = new VBox(10);

        box.setPadding(new Insets(5));
        box.setPrefWidth(270);

        box.getChildren().addAll(
                title,
                scroll
        );

        return box;
    }

    /**
     * Aggiorna il grafico con la Top 10 appena calcolata.
     */
    public void update(List<PortfolioSnapshot> top10) {

        if (top10 == null || top10.isEmpty()) {
            return;
        }

        /*
         * Snapshot successivo.
         */
        snapshotNumber++;

        final int currentSnapshot = snapshotNumber;

        /*
         * Copia per evitare problemi se la lista viene modificata
         * dal thread del runner.
         */
        List<PortfolioSnapshot> copy =
                new ArrayList<>(top10);

        Platform.runLater(() -> {

            String time =
                    java.time.LocalTime.now()
                            .withNano(0)
                            .toString();

            /*
             * Aggiungiamo soltanto i dati delle SIM
             * attualmente nella Top 10.
             */
            for (PortfolioSnapshot snapshot : copy) {

                String id = snapshot.simulationId;

                /*
                 * Recupera o assegna il colore.
                 */
                String color = getColorForSimulation(id);

                XYChart.Series<String, Number> serie =
                        series.get(id);

                /*
                 * Prima volta che questa SIM entra
                 * nel grafico.
                 */
                if (serie == null) {

                    serie = new XYChart.Series<>();

                    serie.setName(id);

                    series.put(id, serie);

                    final XYChart.Series<String, Number> finalSerie =
                            serie;

                    final String finalColor = color;

                    /*
                     * Il nodo grafico viene creato da JavaFX
                     * dopo l'aggiunta della serie.
                     *
                     * Qui applichiamo il colore definitivo.
                     */
                    serie.nodeProperty().addListener(
                            (obs, oldNode, newNode) -> {

                                if (newNode != null) {

                                    newNode.setStyle(
                                            "-fx-stroke: "
                                                    + finalColor
                                                    + ";"
                                    );
                                }
                            }
                    );

                    chart.getData().add(serie);
                }

                /*
                 * IMPORTANTE:
                 *
                 * Se la SIM esce dalla Top 10,
                 * NON aggiungiamo niente.
                 *
                 * Quindi la sua linea rimane ferma.
                 *
                 * Se rientra successivamente,
                 * riprende dal nuovo punto.
                 */
                serie.getData().add(
                        new XYChart.Data<>(
                                time,
                                snapshot.pnlAbsolute
                        )
                );
            }

            /*
             * Aggiorna il pannello laterale.
             *
             * SOLO le 10 SIM attualmente in classifica.
             */
            updateTop10Panel(copy);

            /*
             * Manteniamo il grafico leggibile.
             */
            xAxis.setTickLabelRotation(45);

            /*
             * Limitiamo il numero di punti visualizzati
             * sull'asse X.
             */
            if (currentSnapshot > 30) {

                /*
                 * CategoryAxis non ha un vero range numerico,
                 * quindi lasciamo comunque tutta la storia
                 * delle serie.
                 */
            }
        });
    }

    /**
     * Aggiorna la lista laterale Top 10.
     */
    private void updateTop10Panel(
            List<PortfolioSnapshot> top10) {

        top10Box.getChildren().clear();

        int rank = 1;

        for (PortfolioSnapshot snapshot : top10) {

            String id = snapshot.simulationId;

            String color = getColorForSimulation(id);

            HBox row = new HBox(8);

            row.setAlignment(Pos.CENTER_LEFT);

            Circle circle =
                    new Circle(
                            6,
                            Color.web(color)
                    );

            Label rankLabel =
                    new Label(
                            String.format(
                                    "%2d.",
                                    rank
                            )
                    );

            rankLabel.setMinWidth(25);

            Label simLabel =
                    new Label(id);

            simLabel.setMinWidth(65);

            Label pnlLabel =
                    new Label(
                            String.format(
                                    "%+.2f",
                                    snapshot.pnlAbsolute
                            )
                    );

            pnlLabel.setStyle(
                    "-fx-font-weight: bold;"
            );

            row.getChildren().addAll(
                    circle,
                    rankLabel,
                    simLabel,
                    pnlLabel
            );

            top10Box.getChildren().add(row);

            rank++;
        }
    }

    /**
     * Restituisce sempre lo stesso colore per la stessa SIM.
     */
    private String getColorForSimulation(
            String simulationId) {

        String existing =
                simColors.get(simulationId);

        if (existing != null) {
            return existing;
        }

        /*
         * Estrae il numero dalla stringa SIM-XX.
         */
        int number = extractSimulationNumber(
                simulationId
        );

        /*
         * SIM-1 -> indice 0
         * SIM-100 -> indice 99
         */
        int index = Math.max(
                0,
                Math.min(
                        99,
                        number - 1
                )
        );

        int family = index / 10;

        int shade = index % 10;

        String color =
                createColor(
                        HUES[family],
                        shade
                );

        simColors.put(
                simulationId,
                color
        );

        return color;
    }

    private int extractSimulationNumber(
            String simulationId) {

        try {

            String number =
                    simulationId.replace(
                            "SIM-",
                            ""
                    );

            return Integer.parseInt(number);

        } catch (Exception e) {

            /*
             * Fallback.
             */
            return simColors.size() + 1;
        }
    }

    /**
     * Crea 10 sfumature della stessa famiglia.
     *
     * Più il numero cresce, più il colore diventa luminoso.
     */
    private String createColor(
            double hue,
            int shade) {

        double saturation = 0.70;

        /*
         * 10 tonalità:
         *
         * 0 -> molto scura
         * 9 -> più luminosa
         */
        double brightness =
                0.45 + (shade * 0.055);

        javafx.scene.paint.Color color =
                Color.hsb(
                        hue,
                        saturation,
                        Math.min(
                                brightness,
                                0.95
                        )
                );

        return colorToHex(color);
    }

    private String colorToHex(Color color) {

        int r =
                (int) Math.round(
                        color.getRed() * 255
                );

        int g =
                (int) Math.round(
                        color.getGreen() * 255
                );

        int b =
                (int) Math.round(
                        color.getBlue() * 255
                );

        return String.format(
                "#%02X%02X%02X",
                r,
                g,
                b
        );
    }
}