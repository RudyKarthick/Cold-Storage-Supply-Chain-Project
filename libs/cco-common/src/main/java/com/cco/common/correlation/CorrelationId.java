package com.cco.common.correlation;

import java.util.UUID;
import java.util.regex.Pattern;

public final class CorrelationId {

    public static final String HEADER = "X-Correlation-ID";
    private static final Pattern SAFE_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{7,127}");

    private CorrelationId() {
    }

    public static String generate() {
        return UUID.randomUUID().toString();
    }

    public static boolean isValid(String value) {
        return value != null && SAFE_PATTERN.matcher(value).matches();
    }

    public static String requireValid(String value) {
        if (!isValid(value)) {
            throw new IllegalArgumentException("invalid correlation id");
        }
        return value;
    }

    public static String existingOrNew(String value) {
        return isValid(value) ? value : generate();
    }
}
