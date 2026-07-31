package com.transactionmate.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A tiny, dependency-free JSON helper.
 * It intentionally supports only FLAT JSON objects (string/number/boolean values),
 * which is all this project needs for its request/response bodies.
 * No external libraries are required to build or run TransactionMate.
 */
public class JsonUtil {

    /** Parses a flat JSON object string like {"a":"b","c":1} into a Map<String,String>. */
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null) return map;
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);

        int i = 0;
        int n = json.length();
        while (i < n) {
            // skip whitespace / commas
            while (i < n && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ',')) i++;
            if (i >= n) break;

            // read key
            if (json.charAt(i) != '"') break;
            i++; // move past opening quote
            StringBuilder key = new StringBuilder();
            while (i < n && json.charAt(i) != '"') {
                if (json.charAt(i) == '\\' && i + 1 < n) { i++; }
                key.append(json.charAt(i));
                i++;
            }
            i++; // closing quote

            // skip whitespace and colon
            while (i < n && (Character.isWhitespace(json.charAt(i)) || json.charAt(i) == ':')) i++;

            String value;
            if (i < n && json.charAt(i) == '"') {
                i++; // opening quote
                StringBuilder val = new StringBuilder();
                while (i < n && json.charAt(i) != '"') {
                    if (json.charAt(i) == '\\' && i + 1 < n) {
                        i++;
                        char esc = json.charAt(i);
                        switch (esc) {
                            case 'n': val.append('\n'); break;
                            case 't': val.append('\t'); break;
                            default: val.append(esc);
                        }
                    } else {
                        val.append(json.charAt(i));
                    }
                    i++;
                }
                i++; // closing quote
                value = val.toString();
            } else {
                // number / boolean / null - read until comma or closing brace
                int start = i;
                while (i < n && json.charAt(i) != ',' && json.charAt(i) != '}') i++;
                value = json.substring(start, i).trim();
            }
            map.put(key.toString(), value);
        }
        return map;
    }

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append(""); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String str(String key, String value) {
        return "\"" + escape(key) + "\":\"" + escape(value) + "\"";
    }

    public static String raw(String key, String rawValue) {
        return "\"" + escape(key) + "\":" + rawValue;
    }
}
