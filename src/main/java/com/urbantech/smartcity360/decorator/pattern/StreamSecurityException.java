package com.urbantech.smartcity360.decorator.pattern;

/** Raised when a security layer cannot process or verify a packet. */
public class StreamSecurityException extends RuntimeException {
    public StreamSecurityException(String message) {
        super(message);
    }

    public StreamSecurityException(String message, Throwable cause) {
        super(message, cause);
    }
}
