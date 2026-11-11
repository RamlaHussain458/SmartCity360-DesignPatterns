package com.urbantech.smartcity360.interpreter.pattern;

/** Raised while interpreting a rule against a context (missing variable, wrong operand types...). */
public class EvaluationException extends RuntimeException {
    public EvaluationException(String message) {
        super(message);
    }
}
