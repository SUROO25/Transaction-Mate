package com.transactionmate.util;

import java.util.Base64;
import java.util.Map;

/**
 * Decodes the payload of a Google Identity Services JWT credential.
 *
 * NOTE: For a real production deployment you should VERIFY the token's signature
 * against Google's public keys (see https://developers.google.com/identity/gsi/web/guides/verify-google-id-token)
 * before trusting the contents. This project decodes the payload directly so it can run
 * fully offline for learning / demo / resume-project purposes without extra libraries.
 */
public class JwtUtil {

    public static Map<String, String> decodePayload(String jwt) {
        String[] parts = jwt.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid Google credential token");
        }
        String payloadBase64 = parts[1];
        // JWT uses URL-safe base64 without padding
        byte[] decoded = Base64.getUrlDecoder().decode(padBase64(payloadBase64));
        String json = new String(decoded, java.nio.charset.StandardCharsets.UTF_8);
        return JsonUtil.parseFlatObject(json);
    }

    private static String padBase64(String s) {
        int rem = s.length() % 4;
        if (rem == 0) return s;
        StringBuilder sb = new StringBuilder(s);
        for (int i = 0; i < (4 - rem); i++) sb.append('=');
        return sb.toString();
    }
}
