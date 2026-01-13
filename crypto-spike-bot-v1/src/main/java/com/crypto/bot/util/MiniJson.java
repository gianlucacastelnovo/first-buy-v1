package com.crypto.bot.util;

import java.util.HashMap;
import java.util.Map;

public class MiniJson {

    private final Map<String,Object> map;

    private MiniJson(Map<String,Object> m) {
        this.map = m;
    }

    public static MiniJson parse(String raw) {
        if (raw == null || raw.isEmpty()) return new MiniJson(new HashMap<>());
        raw = raw.trim();
        if (raw.startsWith("{")) raw = raw.substring(1);
        if (raw.endsWith("}")) raw = raw.substring(0, raw.length()-1);

        Map<String,Object> out = new HashMap<>();
        int level = 0;
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (c == '{' || c == '[') level++;
            if (c == '}' || c == ']') level--;
            if (c == ',' && level == 0) {
                putPair(out, sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        putPair(out, sb.toString());
        return new MiniJson(out);
    }

    private static void putPair(Map<String,Object> out, String s) {
        s = s.trim();
        if (s.isEmpty()) return;
        int i = s.indexOf(':');
        if (i < 0) return;
        String k = s.substring(0, i).trim();
        String v = s.substring(i + 1).trim();
        k = strip(k);
        if (v.startsWith("{") && v.endsWith("}")) {
            out.put(k, MiniJson.parse(v));
        } else {
            out.put(k, strip(v));
        }
    }

    private static String strip(String s) {
        s = s.trim();
        if (s.startsWith("\"")) s = s.substring(1);
        if (s.endsWith("\"")) s = s.substring(0, s.length()-1);
        return s;
    }

    public String getStr(String k) {
        Object v = map.get(k);
        return (v instanceof String) ? (String)v : null;
    }

    public Double getDouble(String k) {
        Object v = map.get(k);
        if (v instanceof String) {
            try { return Double.valueOf((String)v); } catch (Exception e) {}
        }
        return null;
    }

    public MiniJson getObj(String k) {
        Object v = map.get(k);
        if (v instanceof MiniJson) return (MiniJson)v;
        return null;
    }
}
