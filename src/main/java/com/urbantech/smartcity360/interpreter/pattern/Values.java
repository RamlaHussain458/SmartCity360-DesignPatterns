package com.urbantech.smartcity360.interpreter.pattern;

import java.util.Objects;

/** Comparison helpers shared by expression nodes. */
final class Values {

    private Values() {
    }

    static boolean equal(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) {
            return Double.compare(x.doubleValue(), y.doubleValue()) == 0;
        }
        if (a instanceof String x && b instanceof String y) {
            return x.equalsIgnoreCase(y);
        }
        return Objects.equals(a, b);
    }

    static double number(Object value, String operator) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        throw new EvaluationException("Operator '" + operator + "' needs numbers but got: " + value);
    }

    static String show(double d) {
        return d == Math.rint(d) ? Long.toString((long) d) : Double.toString(d);
    }
}
