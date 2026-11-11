package com.urbantech.smartcity360.interpreter.pattern;

import java.util.List;
import java.util.stream.Collectors;

/**
 * AbstractExpression of the Interpreter pattern. Each grammar rule is one class:
 * terminal expressions (literals, variables) and non-terminal expressions (comparison, AND, OR, NOT, IN).
 * A parsed rule is a tree of these objects; evaluating the tree interprets the rule.
 */
public interface Expression {

    Object interpret(Context context);

    /** Indented text form of the syntax tree, used by the UI to show how a rule was understood. */
    String tree(String indent);

    default boolean interpretBoolean(Context context) {
        Object result = interpret(context);
        if (result instanceof Boolean b) {
            return b;
        }
        throw new EvaluationException("'" + tree("").trim() + "' is not a true/false condition");
    }

    // ---------- terminal expressions ----------

    record NumberLiteral(double value) implements Expression {
        public Object interpret(Context c) { return value; }
        public String tree(String indent) { return indent + "Number " + Values.show(value) + "\n"; }
    }

    record StringLiteral(String value) implements Expression {
        public Object interpret(Context c) { return value; }
        public String tree(String indent) { return indent + "Text \"" + value + "\"\n"; }
    }

    record BooleanLiteral(boolean value) implements Expression {
        public Object interpret(Context c) { return value; }
        public String tree(String indent) { return indent + "Boolean " + value + "\n"; }
    }

    record Variable(String name) implements Expression {
        public Object interpret(Context c) { return c.lookup(name); }
        public String tree(String indent) { return indent + "Variable " + name + "\n"; }
    }

    // ---------- non-terminal expressions ----------

    record Comparison(Expression left, String operator, Expression right) implements Expression {
        public Object interpret(Context c) {
            Object a = left.interpret(c);
            Object b = right.interpret(c);
            return switch (operator) {
                case "=" -> Values.equal(a, b);
                case "!=" -> !Values.equal(a, b);
                case ">" -> Values.number(a, operator) > Values.number(b, operator);
                case ">=" -> Values.number(a, operator) >= Values.number(b, operator);
                case "<" -> Values.number(a, operator) < Values.number(b, operator);
                case "<=" -> Values.number(a, operator) <= Values.number(b, operator);
                default -> throw new EvaluationException("Unknown operator " + operator);
            };
        }
        public String tree(String indent) {
            return indent + "Compare " + operator + "\n" + left.tree(indent + "  ") + right.tree(indent + "  ");
        }
    }

    record In(Expression value, List<Expression> options) implements Expression {
        public Object interpret(Context c) {
            Object actual = value.interpret(c);
            return options.stream().anyMatch(o -> Values.equal(actual, o.interpret(c)));
        }
        public String tree(String indent) {
            return indent + "In\n" + value.tree(indent + "  ")
                    + options.stream().map(o -> o.tree(indent + "  ")).collect(Collectors.joining());
        }
    }

    record And(Expression left, Expression right) implements Expression {
        public Object interpret(Context c) { return left.interpretBoolean(c) && right.interpretBoolean(c); }
        public String tree(String indent) { return indent + "And\n" + left.tree(indent + "  ") + right.tree(indent + "  "); }
    }

    record Or(Expression left, Expression right) implements Expression {
        public Object interpret(Context c) { return left.interpretBoolean(c) || right.interpretBoolean(c); }
        public String tree(String indent) { return indent + "Or\n" + left.tree(indent + "  ") + right.tree(indent + "  "); }
    }

    record Not(Expression operand) implements Expression {
        public Object interpret(Context c) { return !operand.interpretBoolean(c); }
        public String tree(String indent) { return indent + "Not\n" + operand.tree(indent + "  "); }
    }
}
