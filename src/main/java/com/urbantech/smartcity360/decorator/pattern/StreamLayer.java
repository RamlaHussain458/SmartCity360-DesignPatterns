package com.urbantech.smartcity360.decorator.pattern;

public enum StreamLayer {
    COMPRESSION("Shrinks the reading with GZIP to save bandwidth"),
    ENCRYPTION("Hides the reading with AES-256-GCM"),
    AUTHENTICATION("Signs the reading with HMAC-SHA256 so tampering is detected");

    private final String description;

    StreamLayer(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public static StreamLayer parse(String value) {
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Unknown stream layer: " + value);
        }
    }
}
