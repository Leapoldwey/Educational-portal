package org.example.authservice.utils;

import java.security.SecureRandom;
import java.util.Base64;

public class Token {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64 = Base64.getUrlEncoder().withoutPadding();

    private Token() {}

    public static String generatePlainToken() {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        return BASE64.encodeToString(bytes);
    }
}
