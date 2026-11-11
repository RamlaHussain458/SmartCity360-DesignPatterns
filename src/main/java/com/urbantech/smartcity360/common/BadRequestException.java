package com.urbantech.smartcity360.common;

/** Signals a client error (HTTP 400). */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
