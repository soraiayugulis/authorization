package com.authorizer.domain.authorization;

import java.security.SecureRandom;

public class AuthorizationCodeGenerator {

    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int GROUP_SIZE = 4;
    private static final int GROUP_COUNT = 3;
    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder code = new StringBuilder();
        for (int g = 0; g < GROUP_COUNT; g++) {
            if (g > 0) {
                code.append('-');
            }
            for (int i = 0; i < GROUP_SIZE; i++) {
                code.append(CHARS.charAt(random.nextInt(CHARS.length())));
            }
        }
        return code.toString();
    }
}
