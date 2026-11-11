package com.urbantech.smartcity360.interpreter.pattern;

/** A parsed policy: a named condition tree plus the outcome to report when it matches. */
public record PolicyRule(String name, Expression condition, Outcome outcome, String message) {

    public boolean matches(Context context) {
        return condition.interpretBoolean(context);
    }
}
