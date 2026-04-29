package com.barclays.challenge.util;

import java.security.SecureRandom;

/** Random UK-format sort codes (six digits as {@code XX-XX-XX}). */
public final class SortCodes {
    private static final SecureRandom RANDOM = new SecureRandom();

    private SortCodes() {
    }

    public static String random() {
        return String.format("%02d-%02d-%02d",
                RANDOM.nextInt(100),
                RANDOM.nextInt(100),
                RANDOM.nextInt(100));
    }
}
