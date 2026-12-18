package it.firstbuy.okx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import it.firstbuy.exchange.ExchangeClient;
import it.firstbuy.model.BuyMode;
import it.firstbuy.model.BuyRequestDto;
import it.firstbuy.model.OrderAction;
import it.firstbuy.model.OrderSide;
import it.firstbuy.model.TradeOrder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

public class OkxClientLive implements ExchangeClient {

    private static final String BASE_URL = "https://eea.okx.com";

    /*
     * true  = OKX Demo Trading
     * false = OKX reale
     */
    private static final boolean DEMO_TRADING = false;

    private static final long ORDER_TIMEOUT_MS = 30_000L;

    private static final String SWAP_TD_MODE = "isolated";

    private final HttpClient http;
    private final ObjectMapper objectMapper;

    private final String apiKey;
    private final String secretKey;
    private final String passphrase;

    public OkxClientLive() {

        OkxCredentials credentials = OkxCredentials.load();

        this.apiKey = credentials.getApiKey();
        this.secretKey = credentials.getSecretKey();
        this.passphrase = credentials.getPassphrase();

        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper();
        testAccountSwapInstruments();
    }

    /*
     * ============================================================
     * NUOVO FLUSSO BUY
     * ============================================================
     */

    public void executeOrder(BuyRequestDto request) {

        validateRequest(request);

        try {

            System.out.println();
            System.out.println("==========================================");
            System.out.println("             OKX EXECUTION");
            System.out.println("==========================================");

            System.out.println("Crypto       : " + request.crypto());
            System.out.println("Symbol       : " + request.symbol());
            System.out.println("Side         : " + request.side());
            System.out.println("Action       : " + request.action());
            System.out.println("Mode         : " + request.mode());
            System.out.println("Amount USDC  : " + request.amountUsdc());
            System.out.println("Leverage     : " + request.leverage());
            System.out.println("Price        : " + request.price());
            System.out.println("Client ID    : " + request.clientOrderId());
            System.out.println("Demo Trading : " + DEMO_TRADING);

            System.out.println("==========================================");

            /*
             * Se il simbolo termina con -SWAP,
             * lo trattiamo come perpetual SWAP.
             */
            if (isSwap(request)) {

                executeSwapOrder(request);

            } else {

                executeSpotOrMarginOrder(request);
            }

            System.out.println("==========================================");
            System.out.println("OKX ORDINE FILLED");
            System.out.println("==========================================");

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Errore esecuzione ordine OKX: "
                            + e.getMessage(),
                    e
            );
        }
    }
    private void testAccountSwapInstruments() {
        try {
            JsonNode response =
                    get("/api/v5/account/instruments?instType=SWAP");

            System.out.println();
            System.out.println("==========================================");
            System.out.println("OKX ACCOUNT SWAP INSTRUMENTS");
            System.out.println("==========================================");
            System.out.println(response);

            JsonNode data = response.path("data");

            if (!data.isArray() || data.isEmpty()) {
                System.out.println("NESSUN SWAP DISPONIBILE PER L'ACCOUNT/API KEY");
            } else {
                System.out.println("SWAP DISPONIBILI: " + data.size());

                for (JsonNode instrument : data) {
                    System.out.println(
                            instrument.path("instId").asText()
                                    + " | "
                                    + instrument.path("state").asText()
                                    + " | ctType="
                                    + instrument.path("ctType").asText()
                                    + " | ctVal="
                                    + instrument.path("ctVal").asText()
                    );
                }
            }

            System.out.println("==========================================");

        } catch (Exception e) {
            System.err.println("ERRORE ACCOUNT SWAP INSTRUMENTS");
            System.err.println(e.getMessage());
        }
    }
    /*
     * ============================================================
     * SWAP
     * ============================================================
     */

    private void executeSwapOrder(BuyRequestDto request)
            throws Exception {

        System.out.println();
        System.out.println("OKX MARKET TYPE: SWAP");

        /*
         * Leggiamo la configurazione dell'account.
         *
         * Possibili valori:
         * net_mode
         * long_short_mode
         */
        String posMode = getPositionMode();

        System.out.println(
                "OKX POSITION MODE: " + posMode
        );

        /*
         * Recuperiamo i parametri reali dello strumento.
         */
        SwapInstrument instrument =
                getSwapInstrument(request.symbol());

        System.out.println(
                "OKX SWAP INSTRUMENT:"
                        + " instId=" + instrument.instId()
                        + " ctType=" + instrument.ctType()
                        + " ctVal=" + instrument.ctVal()
                        + " lotSz=" + instrument.lotSz()
                        + " minSz=" + instrument.minSz()
                        + " tickSz=" + instrument.tickSz()
        );

        /*
         * Posizione:
         *
         * OPEN BUY  -> long
         * OPEN SELL -> short
         * CLOSE SELL -> long
         * CLOSE BUY  -> short
         */
        String posSide = null;

        if ("long_short_mode".equalsIgnoreCase(posMode)) {

            posSide = determinePosSide(request);

            System.out.println(
                    "OKX POS SIDE: " + posSide
            );
        }

        /*
         * Impostiamo leverage.
         *
         * In long/short mode OKX richiede posSide
         * per isolated SWAP.
         */
        setSwapLeverage(
                request,
                posMode,
                posSide
        );

        /*
         * Costruiamo l'ordine.
         */
        ObjectNode body =
                buildSwapOrderBody(
                        request,
                        instrument,
                        posMode,
                        posSide
                );

        String bodyJson =
                objectMapper.writeValueAsString(body);

        System.out.println();
        System.out.println("OKX SWAP REQUEST: " + bodyJson);

        /*
         * Invio ordine.
         */
        JsonNode response =
                post(
                        "/api/v5/trade/order",
                        bodyJson
                );

        String orderId =
                extractOrderId(response);

        System.out.println(
                "OKX ORDER ID: " + orderId
        );

        /*
         * Aspettiamo FILLED.
         */
        waitForFilled(
                request.symbol(),
                orderId,
                request.clientOrderId()
        );
    }

    /*
     * ============================================================
     * BUILD SWAP ORDER
     * ============================================================
     */

    private ObjectNode buildSwapOrderBody(
            BuyRequestDto request,
            SwapInstrument instrument,
            String posMode,
            String posSide) {

        ObjectNode body =
                objectMapper.createObjectNode();

        body.put(
                "instId",
                request.symbol()
        );

        body.put(
                "tdMode",
                SWAP_TD_MODE
        );

        body.put(
                "clOrdId",
                request.clientOrderId()
        );

        body.put(
                "side",
                request.side()
                        .name()
                        .toLowerCase()
        );

        /*
         * posSide SOLO per SWAP long/short.
         */
        if ("long_short_mode".equalsIgnoreCase(posMode)) {

            body.put(
                    "posSide",
                    posSide
            );
        }

        boolean market =
                request.price().signum() == 0;

        if (market) {

            body.put(
                    "ordType",
                    "market"
            );

        } else {

            body.put(
                    "ordType",
                    "limit"
            );

            body.put(
                    "px",
                    normalizePrice(
                            request.price(),
                            instrument.tickSz()
                    )
            );
        }

        /*
         * SWAP:
         *
         * sz = numero contratti.
         */
        BigDecimal contracts =
                calculateSwapContracts(
                        request,
                        instrument
                );

        body.put(
                "sz",
                contracts
                        .stripTrailingZeros()
                        .toPlainString()
        );

        /*
         * In net mode CLOSE usa reduceOnly.
         *
         * In long/short mode OKX considera le chiusure
         * come riduzione della posizione; reduceOnly non
         * viene inviato.
         */
        if ("net_mode".equalsIgnoreCase(posMode)
                && request.action() == OrderAction.CLOSE) {

            body.put(
                    "reduceOnly",
                    true
            );
        }

        return body;
    }

    /*
     * ============================================================
     * CALCOLO CONTRATTI SWAP
     * ============================================================
     */

    private BigDecimal calculateSwapContracts(
            BuyRequestDto request,
            SwapInstrument instrument) {

        BigDecimal price =
                request.price();

        if (price.signum() == 0) {

            price =
                    getLastPrice(
                            request.symbol()
                    );
        }

        /*
         * amountUsdc = capitale/margine richiesto
         *
         * leverage = leva
         *
         * notional = amount * leverage
         */
        BigDecimal notional =
                request.amountUsdc()
                        .multiply(request.leverage());

        BigDecimal contracts;

        /*
         * INVERSE
         *
         * BTC-USD-SWAP:
         *
         * ctVal = 100 USD per contratto
         *
         * Notional USD = contracts * ctVal
         *
         * quindi:
         *
         * contracts = notional / ctVal
         */
        if ("inverse".equalsIgnoreCase(
                instrument.ctType())) {

            contracts =
                    notional.divide(
                            instrument.ctVal(),
                            12,
                            RoundingMode.DOWN
                    );

        } else {

            /*
             * LINEAR
             *
             * Notional =
             * contracts * ctVal * price
             *
             * quindi:
             *
             * contracts =
             * notional / (ctVal * price)
             */
            BigDecimal denominator =
                    instrument.ctVal()
                            .multiply(price);

            contracts =
                    notional.divide(
                            denominator,
                            12,
                            RoundingMode.DOWN
                    );
        }

        /*
         * Adattiamo al lotSz.
         */
        contracts =
                floorToStep(
                        contracts,
                        instrument.lotSz()
                );

        if (contracts.compareTo(
                instrument.minSz()) < 0) {

            throw new IllegalArgumentException(
                    "Quantità SWAP troppo piccola. "
                            + "Contratti calcolati="
                            + contracts
                            + " minSz="
                            + instrument.minSz()
            );
        }

        System.out.println(
                "SWAP PRICE       : " + price
        );

        System.out.println(
                "SWAP NOTIONAL    : " + notional
        );

        System.out.println(
                "SWAP CONTRACTS   : " + contracts
        );

        return contracts;
    }

    /*
     * ============================================================
     * LEVERAGE SWAP
     * ============================================================
     */

    private void setSwapLeverage(
            BuyRequestDto request,
            String posMode,
            String posSide)
            throws Exception {

        ObjectNode body =
                objectMapper.createObjectNode();

        body.put(
                "instId",
                request.symbol()
        );

        body.put(
                "lever",
                request.leverage()
                        .stripTrailingZeros()
                        .toPlainString()
        );

        body.put(
                "mgnMode",
                SWAP_TD_MODE
        );

        /*
         * In isolated + long/short,
         * OKX richiede posSide.
         */
        if ("long_short_mode".equalsIgnoreCase(
                posMode)) {

            body.put(
                    "posSide",
                    posSide
            );
        }

        System.out.println(
                "OKX SET SWAP LEVERAGE REQUEST: "
                        + body
        );

        post(
                "/api/v5/account/set-leverage",
                objectMapper.writeValueAsString(body)
        );

        System.out.println(
                "SWAP Leverage OKX impostato: "
                        + request.leverage()
        );
    }

    /*
     * ============================================================
     * POSITION MODE
     * ============================================================
     */

    private String getPositionMode()
            throws Exception {

        JsonNode response =
                get(
                        "/api/v5/account/config"
                );

        String posMode =
                response
                        .path("data")
                        .path(0)
                        .path("posMode")
                        .asText();

        if (posMode == null
                || posMode.isBlank()) {

            throw new IllegalStateException(
                    "OKX non ha restituito posMode"
            );
        }

        return posMode;
    }

    /*
     * ============================================================
     * POS SIDE
     * ============================================================
     */

    private String determinePosSide(
            BuyRequestDto request) {

        /*
         * OPEN BUY  = LONG
         * OPEN SELL = SHORT
         *
         * CLOSE SELL = LONG
         * CLOSE BUY  = SHORT
         */

        if (request.action()
                == OrderAction.OPEN) {

            if (request.side()
                    == OrderSide.BUY) {

                return "long";

            } else {

                return "short";
            }
        }

        /*
         * CLOSE
         */

        if (request.side()
                == OrderSide.SELL) {

            return "long";

        } else {

            return "short";
        }
    }

    /*
     * ============================================================
     * SWAP INSTRUMENT
     * ============================================================
     */

//    private SwapInstrument getSwapInstrument(
//            String symbol)
//            throws Exception {
//
//        JsonNode response =
//                get(
//                        "/api/v5/account/instruments?instType=SWAP"
//                );
//
//        for (JsonNode item :
//                response.path("data")) {
//
//            String instId =
//                    item.path("instId")
//                            .asText();
//
//            if (!symbol.equalsIgnoreCase(instId)) {
//                continue;
//            }
//
//            String state =
//                    item.path("state")
//                            .asText();
//
//            if (!"live".equalsIgnoreCase(state)) {
//
//                throw new IllegalStateException(
//                        "Strumento SWAP non live: "
//                                + symbol
//                                + " state="
//                                + state
//                );
//            }
//
//            return new SwapInstrument(
//                    instId,
//                    item.path("ctType").asText(),
//                    decimal(
//                            item.path("ctVal").asText()
//                    ),
//                    decimal(
//                            item.path("lotSz").asText()
//                    ),
//                    decimal(
//                            item.path("minSz").asText()
//                    ),
//                    decimal(
//                            item.path("tickSz").asText()
//                    )
//            );
//        }
//
//        throw new IllegalStateException(
//                "Strumento SWAP non trovato: "
//                        + symbol
//        );
//    }

    /*
     * ============================================================
     * SPOT / VECCHIO MARGIN
     * ============================================================
     */

    private void executeSpotOrMarginOrder(
            BuyRequestDto request)
            throws Exception {

        /*
         * Questo ramo mantiene la logica precedente
         * per SPOT e MARGIN classico.
         */

        if (request.mode() == BuyMode.MARGIN) {

            setMarginLeverage(request);
        }

        ObjectNode body =
                buildOrderBody(request);

        String bodyJson =
                objectMapper.writeValueAsString(body);

        System.out.println(
                "OKX REQUEST: " + bodyJson
        );

        JsonNode response =
                post(
                        "/api/v5/trade/order",
                        bodyJson
                );

        String orderId =
                extractOrderId(response);

        System.out.println(
                "OKX ORDER ID: " + orderId
        );

        waitForFilled(
                request.symbol(),
                orderId,
                request.clientOrderId()
        );
    }

    /*
     * ============================================================
     * BUILD SPOT / MARGIN
     * ============================================================
     */

    private ObjectNode buildOrderBody(
            BuyRequestDto request) {

        ObjectNode body =
                objectMapper.createObjectNode();

        body.put(
                "instId",
                request.symbol()
        );

        if (request.mode() == BuyMode.SPOT) {

            body.put(
                    "tdMode",
                    "cash"
            );

        } else {

            body.put(
                    "tdMode",
                    "isolated"
            );

            body.put(
                    "ccy",
                    quoteCurrency(
                            request.symbol()
                    )
            );
        }

        body.put(
                "clOrdId",
                request.clientOrderId()
        );

        body.put(
                "side",
                request.side()
                        .name()
                        .toLowerCase()
        );

        boolean market =
                request.price().signum() == 0;

        if (market) {

            body.put(
                    "ordType",
                    "market"
            );

        } else {

            body.put(
                    "ordType",
                    "limit"
            );

            body.put(
                    "px",
                    request.price()
                            .stripTrailingZeros()
                            .toPlainString()
            );
        }

        if (request.mode() == BuyMode.SPOT) {

            addSpotSize(
                    body,
                    request,
                    market
            );

        } else {

            addMarginSize(
                    body,
                    request,
                    market
            );
        }

        if (request.mode() == BuyMode.MARGIN
                && request.action()
                == OrderAction.CLOSE) {

            body.put(
                    "reduceOnly",
                    false
            );
        }

        return body;
    }

    /*
     * ============================================================
     * SPOT SIZE
     * ============================================================
     */

    private void addSpotSize(
            ObjectNode body,
            BuyRequestDto request,
            boolean market) {

        BigDecimal amount =
                request.amountUsdc();

        if (market
                && request.side()
                == OrderSide.BUY) {

            body.put(
                    "sz",
                    amount
                            .stripTrailingZeros()
                            .toPlainString()
            );

            body.put(
                    "tgtCcy",
                    "quote_ccy"
            );

            return;
        }

        BigDecimal price =
                request.price();

        if (market) {

            price =
                    getLastPrice(
                            request.symbol()
                    );
        }

        BigDecimal quantity =
                amount.divide(
                        price,
                        12,
                        RoundingMode.DOWN
                );

        body.put(
                "sz",
                quantity
                        .stripTrailingZeros()
                        .toPlainString()
        );

        if (market
                && request.side()
                == OrderSide.SELL) {

            body.put(
                    "tgtCcy",
                    "base_ccy"
            );
        }
    }

    /*
     * ============================================================
     * MARGIN SIZE
     * ============================================================
     */

    private void addMarginSize(
            ObjectNode body,
            BuyRequestDto request,
            boolean market) {

        BigDecimal price =
                request.price();

        if (market) {

            price =
                    getLastPrice(
                            request.symbol()
                    );
        }

        BigDecimal notional =
                request.amountUsdc()
                        .multiply(
                                request.leverage()
                        );

        BigDecimal quantity =
                notional.divide(
                        price,
                        12,
                        RoundingMode.DOWN
                );

        body.put(
                "sz",
                quantity
                        .stripTrailingZeros()
                        .toPlainString()
        );
    }

    /*
     * ============================================================
     * MARGIN LEVERAGE
     * ============================================================
     */

    private void setMarginLeverage(
            BuyRequestDto request)
            throws Exception {

        ObjectNode body =
                objectMapper.createObjectNode();

        body.put(
                "instId",
                request.symbol()
        );

        body.put(
                "lever",
                request.leverage()
                        .stripTrailingZeros()
                        .toPlainString()
        );

        body.put(
                "mgnMode",
                "isolated"
        );

        System.out.println(
                "OKX SET MARGIN LEVERAGE REQUEST: "
                        + body
        );

        post(
                "/api/v5/account/set-leverage",
                objectMapper.writeValueAsString(body)
        );

        System.out.println(
                "Margin leverage OKX impostato: "
                        + request.leverage()
        );
    }

    /*
     * ============================================================
     * WAIT FILLED
     * ============================================================
     */

    private void waitForFilled(
            String symbol,
            String orderId,
            String clientOrderId)
            throws Exception {

        long start =
                System.currentTimeMillis();

        while (
                System.currentTimeMillis()
                        - start
                        < ORDER_TIMEOUT_MS) {

            JsonNode response =
                    getOrder(
                            symbol,
                            orderId,
                            clientOrderId
                    );

            JsonNode data =
                    response
                            .path("data")
                            .path(0);

            String state =
                    data.path("state")
                            .asText();

            String avgPx =
                    data.path("avgPx")
                            .asText();

            String accFillSz =
                    data.path("accFillSz")
                            .asText();

            System.out.println(
                    "OKX STATE="
                            + state
                            + " qty="
                            + accFillSz
                            + " avgPx="
                            + avgPx
            );

            if ("filled".equalsIgnoreCase(state)) {
                return;
            }

            if ("canceled".equalsIgnoreCase(state)
                    || "mmp_canceled"
                    .equalsIgnoreCase(state)) {

                throw new IllegalStateException(
                        "Ordine cancellato: "
                                + state
                );
            }

            Thread.sleep(2_000L);
        }

        System.out.println(
                "Timeout ordine OKX -> CANCEL"
        );

        cancelOrderById(
                symbol,
                orderId,
                clientOrderId
        );

        throw new IllegalStateException(
                "Ordine non FILLED entro "
                        + ORDER_TIMEOUT_MS
                        + " ms"
        );
    }

    /*
     * ============================================================
     * GET ORDER
     * ============================================================
     */

    private JsonNode getOrder(
            String symbol,
            String orderId,
            String clientOrderId)
            throws Exception {

        String query;

        if (orderId != null
                && !orderId.isBlank()) {

            query =
                    "?instId="
                            + urlEncode(symbol)
                            + "&ordId="
                            + urlEncode(orderId);

        } else {

            query =
                    "?instId="
                            + urlEncode(symbol)
                            + "&clOrdId="
                            + urlEncode(clientOrderId);
        }

        return get(
                "/api/v5/trade/order"
                        + query
        );
    }

    /*
     * ============================================================
     * CANCEL
     * ============================================================
     */

    private void cancelOrderById(
            String symbol,
            String orderId,
            String clientOrderId)
            throws Exception {

        ObjectNode body =
                objectMapper.createObjectNode();

        body.put(
                "instId",
                symbol
        );

        if (orderId != null
                && !orderId.isBlank()) {

            body.put(
                    "ordId",
                    orderId
            );

        } else {

            body.put(
                    "clOrdId",
                    clientOrderId
            );
        }

        post(
                "/api/v5/trade/cancel-order",
                objectMapper.writeValueAsString(body)
        );
    }

    /*
     * ============================================================
     * LAST PRICE
     * ============================================================
     */

    private BigDecimal getLastPrice(
            String symbol) {

        try {

            String path =
                    "/api/v5/market/ticker?instId="
                            + urlEncode(symbol);

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(
                                    URI.create(
                                            BASE_URL + path
                                    )
                            )
                            .timeout(
                                    Duration.ofSeconds(10)
                            )
                            .GET()
                            .build();

            HttpResponse<String> response =
                    http.send(
                            request,
                            HttpResponse.BodyHandlers
                                    .ofString()
                    );

            if (response.statusCode() != 200) {

                throw new IllegalStateException(
                        "Ticker HTTP "
                                + response.statusCode()
                );
            }

            JsonNode root =
                    objectMapper.readTree(
                            response.body()
                    );

            checkOkxCode(root);

            String last =
                    root.path("data")
                            .path(0)
                            .path("last")
                            .asText();

            if (last == null
                    || last.isBlank()) {

                throw new IllegalStateException(
                        "Prezzo OKX non disponibile"
                );
            }

            return new BigDecimal(last);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Errore ticker OKX: "
                            + e.getMessage(),
                    e
            );
        }
    }

    /*
     * ============================================================
     * POST
     * ============================================================
     */

    private JsonNode post(
            String path,
            String body)
            throws Exception {

        String timestamp =
                Instant.now()
                        .truncatedTo(
                                ChronoUnit.MILLIS
                        )
                        .toString();

        String signature =
                createSignature(
                        timestamp,
                        "POST",
                        path,
                        body
                );

        HttpRequest.Builder builder =
                HttpRequest.newBuilder()
                        .uri(
                                URI.create(
                                        BASE_URL + path
                                )
                        )
                        .timeout(
                                Duration.ofSeconds(15)
                        )
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .header(
                                "OK-ACCESS-KEY",
                                apiKey
                        )
                        .header(
                                "OK-ACCESS-SIGN",
                                signature
                        )
                        .header(
                                "OK-ACCESS-TIMESTAMP",
                                timestamp
                        )
                        .header(
                                "OK-ACCESS-PASSPHRASE",
                                passphrase
                        );

        if (DEMO_TRADING) {

            builder.header(
                    "x-simulated-trading",
                    "1"
            );
        }

        HttpRequest request =
                builder.POST(
                                HttpRequest.BodyPublishers
                                        .ofString(body)
                        )
                        .build();

        HttpResponse<String> response =
                http.send(
                        request,
                        HttpResponse.BodyHandlers
                                .ofString()
                );

        if (response.statusCode() != 200) {

            throw new IllegalStateException(
                    "OKX HTTP "
                            + response.statusCode()
                            + ": "
                            + response.body()
            );
        }

        JsonNode root =
                objectMapper.readTree(
                        response.body()
                );

        checkOkxCode(root);

        return root;
    }

    /*
     * ============================================================
     * GET
     * ============================================================
     */

    private JsonNode get(
            String path)
            throws Exception {

        String timestamp =
                Instant.now()
                        .truncatedTo(
                                ChronoUnit.MILLIS
                        )
                        .toString();

        String signature =
                createSignature(
                        timestamp,
                        "GET",
                        path,
                        ""
                );

        HttpRequest.Builder builder =
                HttpRequest.newBuilder()
                        .uri(
                                URI.create(
                                        BASE_URL + path
                                )
                        )
                        .timeout(
                                Duration.ofSeconds(15)
                        )
                        .header(
                                "OK-ACCESS-KEY",
                                apiKey
                        )
                        .header(
                                "OK-ACCESS-SIGN",
                                signature
                        )
                        .header(
                                "OK-ACCESS-TIMESTAMP",
                                timestamp
                        )
                        .header(
                                "OK-ACCESS-PASSPHRASE",
                                passphrase
                        );

        if (DEMO_TRADING) {

            builder.header(
                    "x-simulated-trading",
                    "1"
            );
        }

        HttpRequest request =
                builder.GET()
                        .build();

        HttpResponse<String> response =
                http.send(
                        request,
                        HttpResponse.BodyHandlers
                                .ofString()
                );

        if (response.statusCode() != 200) {

            throw new IllegalStateException(
                    "OKX HTTP "
                            + response.statusCode()
                            + ": "
                            + response.body()
            );
        }

        JsonNode root =
                objectMapper.readTree(
                        response.body()
                );

        checkOkxCode(root);

        return root;
    }

    /*
     * ============================================================
     * SIGNATURE
     * ============================================================
     */

    private String createSignature(
            String timestamp,
            String method,
            String requestPath,
            String body)
            throws Exception {

        String preHash =
                timestamp
                        + method
                        + requestPath
                        + body;

        Mac mac =
                Mac.getInstance(
                        "HmacSHA256"
                );

        SecretKeySpec secretKeySpec =
                new SecretKeySpec(
                        secretKey.getBytes(
                                StandardCharsets.UTF_8
                        ),
                        "HmacSHA256"
                );

        mac.init(secretKeySpec);

        byte[] hash =
                mac.doFinal(
                        preHash.getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        return Base64.getEncoder()
                .encodeToString(hash);
    }

    /*
     * ============================================================
     * OKX RESPONSE CHECK
     * ============================================================
     */

    private void checkOkxCode(
            JsonNode root) {

        String code =
                root.path("code")
                        .asText();

        if (!"0".equals(code)) {

            throw new IllegalStateException(
                    "OKX code="
                            + code
                            + " msg="
                            + root.path("msg")
                                    .asText()
            );
        }

        JsonNode data =
                root.path("data");

        if (data.isArray()
                && !data.isEmpty()) {

            JsonNode first =
                    data.get(0);

            if (first.has("sCode")) {

                String sCode =
                        first.path("sCode")
                                .asText();

                if (!"0".equals(sCode)) {

                    throw new IllegalStateException(
                            "OKX sCode="
                                    + sCode
                                    + " sMsg="
                                    + first.path("sMsg")
                                            .asText()
                    );
                }
            }
        }
    }

    /*
     * ============================================================
     * ORDER ID
     * ============================================================
     */

    private String extractOrderId(
            JsonNode response) {

        String orderId =
                response
                        .path("data")
                        .path(0)
                        .path("ordId")
                        .asText();

        if (orderId == null
                || orderId.isBlank()) {

            throw new IllegalStateException(
                    "OKX non ha restituito ordId"
            );
        }

        return orderId;
    }

    /*
     * ============================================================
     * SYMBOL
     * ============================================================
     */

    private String quoteCurrency(
            String symbol) {

        String[] parts =
                symbol.split("-");

        if (parts.length < 2) {

            throw new IllegalArgumentException(
                    "Symbol OKX non valido: "
                            + symbol
            );
        }

        return parts[1];
    }

    /*
     * ============================================================
     * UTILITY
     * ============================================================
     */

    private boolean isSwap(
            BuyRequestDto request) {

        return request.symbol()
                .toUpperCase()
                .endsWith("-SWAP");
    }

    private BigDecimal decimal(
            String value) {

        if (value == null
                || value.isBlank()) {

            throw new IllegalArgumentException(
                    "Valore numerico OKX vuoto"
            );
        }

        return new BigDecimal(value);
    }

    private BigDecimal floorToStep(
            BigDecimal value,
            BigDecimal step) {

        if (step.signum() <= 0) {
            return value;
        }

        BigDecimal units =
                value.divide(
                        step,
                        0,
                        RoundingMode.DOWN
                );

        return units.multiply(step);
    }

    private String normalizePrice(
            BigDecimal price,
            BigDecimal tickSz) {

        return floorToStep(
                price,
                tickSz
        )
                .stripTrailingZeros()
                .toPlainString();
    }

    private String urlEncode(
            String value) {

        return URLEncoder.encode(
                value,
                StandardCharsets.UTF_8
        );
    }

    /*
     * ============================================================
     * VALIDATION
     * ============================================================
     */

    private void validateRequest(
            BuyRequestDto request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "request null"
            );
        }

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

        if (request.clientOrderId().length() > 32) {

            throw new IllegalArgumentException(
                    "clientOrderId massimo 32 caratteri"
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

    /*
     * ============================================================
     * SWAP INSTRUMENT RECORD
     * ============================================================
     */

    private record SwapInstrument(
            String instId,
            String ctType,
            BigDecimal ctVal,
            BigDecimal lotSz,
            BigDecimal minSz,
            BigDecimal tickSz
    ) {}

    /*
     * ============================================================
     * VECCHIO ExchangeClient
     * ============================================================
     */

    @Override
    public void placeOrder(
            TradeOrder order) {

        throw new UnsupportedOperationException(
                "Usare executeOrder(BuyRequestDto)"
        );
    }

    @Override
    public void updateOrderStatus(
            TradeOrder order) {

        throw new UnsupportedOperationException(
                "Usare executeOrder(BuyRequestDto)"
        );
    }
    private SwapInstrument getSwapInstrument(
            String symbol)
            throws Exception {

        String path =
                "/api/v5/public/instruments"
                        + "?instType=SWAP"
                        + "&instId="
                        + urlEncode(symbol);

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(
                                URI.create(
                                        BASE_URL + path
                                )
                        )
                        .timeout(
                                Duration.ofSeconds(10)
                        )
                        .GET()
                        .build();

        HttpResponse<String> response =
                http.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (response.statusCode() != 200) {

            throw new IllegalStateException(
                    "OKX PUBLIC INSTRUMENT HTTP "
                            + response.statusCode()
                            + ": "
                            + response.body()
            );
        }

        JsonNode root =
                objectMapper.readTree(
                        response.body()
                );

        checkOkxCode(root);

        JsonNode data =
                root.path("data");

        if (!data.isArray()
                || data.isEmpty()) {

            throw new IllegalStateException(
                    "Strumento SWAP non trovato: "
                            + symbol
            );
        }

        JsonNode item =
                data.get(0);

        String instId =
                item.path("instId").asText();

        String state =
                item.path("state").asText();

        if (!symbol.equalsIgnoreCase(instId)) {

            throw new IllegalStateException(
                    "OKX ha restituito uno strumento diverso: "
                            + instId
            );
        }

        if (!"live".equalsIgnoreCase(state)) {

            throw new IllegalStateException(
                    "Strumento SWAP non live: "
                            + symbol
                            + " state="
                            + state
            );
        }

        SwapInstrument instrument =
                new SwapInstrument(
                        instId,
                        item.path("ctType").asText(),
                        decimal(
                                item.path("ctVal").asText()
                        ),
                        decimal(
                                item.path("lotSz").asText()
                        ),
                        decimal(
                                item.path("minSz").asText()
                        ),
                        decimal(
                                item.path("tickSz").asText()
                        )
                );

        System.out.println(
                "OKX SWAP INSTRUMENT:"
                        + " instId=" + instrument.instId()
                        + " ctType=" + instrument.ctType()
                        + " ctVal=" + instrument.ctVal()
                        + " lotSz=" + instrument.lotSz()
                        + " minSz=" + instrument.minSz()
                        + " tickSz=" + instrument.tickSz()
        );

        return instrument;
    }
    @Override
    public void cancelOrder(
            TradeOrder order) {

        throw new UnsupportedOperationException(
                "Usare executeOrder(BuyRequestDto)"
        );
    }
}