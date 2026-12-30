package com.sentinelx.service;

import java.security.SecureRandom;

/** Human readable business identifiers. */
final class References {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();

    private References() {
    }

    static String next(String prefix) {
        StringBuilder out = new StringBuilder(prefix).append('-');
        for (int i = 0; i < 10; i++) out.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        return out.toString();
    }

    static String accountNumber() {
        return "SX%010d".formatted(RANDOM.nextLong(10_000_000_000L));
    }
}
