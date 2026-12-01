package com.lifegrid.service;

/** Small string helpers for user input. */
final class Text {
    private Text() {}

    /** Trims the value; blank becomes null. */
    static String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String cleanOr(String value, String fallback) {
        String cleaned = clean(value);
        return cleaned == null ? fallback : cleaned;
    }
}
