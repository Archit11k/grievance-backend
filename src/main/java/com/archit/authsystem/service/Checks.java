package com.archit.authsystem.service;

import java.nio.charset.StandardCharsets;

final class Checks {
    private Checks() {}

    static void required(String value, String field, int limit) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        length(value, field, limit);
    }

    static void length(String value, String field, int limit) {
        if (value != null && value.length() > limit) {
            throw new IllegalArgumentException(field + " exceeds " + limit + " characters");
        }
    }

    static void password(String value) {
        required(value, "Password", 72);
        if (value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password exceeds 72 bytes");
        }
    }
}
