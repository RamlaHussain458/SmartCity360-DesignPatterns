package com.urbantech.smartcity360.common;

/** Signals a missing resource (HTTP 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
