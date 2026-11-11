package com.urbantech.smartcity360.interpreter.pattern;

import com.urbantech.smartcity360.common.BadRequestException;

/** Raised when policy text does not follow the grammar; carries the offending position. */
public class PolicySyntaxException extends BadRequestException {

    private final int position;

    public PolicySyntaxException(String message, int position) {
        super(message + " (at position " + position + ")");
        this.position = position;
    }

    public int getPosition() {
        return position;
    }
}
