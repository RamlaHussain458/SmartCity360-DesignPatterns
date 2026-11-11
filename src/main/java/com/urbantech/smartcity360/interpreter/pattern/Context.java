package com.urbantech.smartcity360.interpreter.pattern;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The interpreter context: the facts (noise level, hour, zone...) a rule is evaluated against. */
public class Context {

    private final Map<String, Object> variables = new HashMap<>();

    public Context(Map<String, Object> values) {
        values.forEach((k, v) -> variables.put(k.toLowerCase(Locale.ROOT), v));
    }

    public Object lookup(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (!variables.containsKey(key)) {
            throw new EvaluationException("Variable '" + name + "' was not provided");
        }
        return variables.get(key);
    }
}
