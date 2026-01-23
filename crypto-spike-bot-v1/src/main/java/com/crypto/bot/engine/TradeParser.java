package com.crypto.bot.engine;

import org.json.JSONObject;

import com.crypto.bot.ws.TradeEvent;

public class TradeParser {

    /**
     * Parsing robusto Binance multi-stream @trade
     * Esempio payload:
     * {
     *   "stream":"solusdc@trade",
     *   "data":{
     *      "e":"trade",
     *      "E":1672515782136,
     *      "s":"SOLUSDC",
     *      "t":12345678,
     *      "p":"25.013",
     *      "q":"10.5",
     *      "b":88,
     *      "a":50,
     *      "T":1672515782136,
     *      "m":false
     *   }
     * }
     */
    public static TradeEvent parse(String json) {
        try {
            JSONObject root = new JSONObject(json);

            // multi-stream: { stream:"...", data:{...} }
            if (!root.has("data")) return null;
            JSONObject data = root.getJSONObject("data");

            // tipo evento
            if (!"trade".equals(data.optString("e"))) return null;

            TradeEvent te = new TradeEvent();

            // symbol (UPPERCASE coerente col resto)
            te.symbol = data.getString("s");

            // price/qty double
            te.price = parseDouble(data.optString("p", null));
            te.qty   = parseDouble(data.optString("q", null));

            // timestamp (preferisco T se presente)
            if (data.has("T")) te.ts = data.getLong("T");
            else if (data.has("E")) te.ts = data.getLong("E");
            else te.ts = System.currentTimeMillis();

            // buyer maker flag
            te.buyerMaker = data.optBoolean("m", false);

            return te;
        } catch (Exception ignore) {
            return null;
        }
    }

    private static double parseDouble(String s) {
        if (s == null || s.isEmpty()) return 0.0;
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0;
        }
    }
}