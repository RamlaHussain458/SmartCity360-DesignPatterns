package com.urbantech.smartcity360.interpreter.pattern;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.urbantech.smartcity360.interpreter.pattern.Expression.And;
import com.urbantech.smartcity360.interpreter.pattern.Expression.BooleanLiteral;
import com.urbantech.smartcity360.interpreter.pattern.Expression.Comparison;
import com.urbantech.smartcity360.interpreter.pattern.Expression.In;
import com.urbantech.smartcity360.interpreter.pattern.Expression.Not;
import com.urbantech.smartcity360.interpreter.pattern.Expression.NumberLiteral;
import com.urbantech.smartcity360.interpreter.pattern.Expression.Or;
import com.urbantech.smartcity360.interpreter.pattern.Expression.StringLiteral;
import com.urbantech.smartcity360.interpreter.pattern.Expression.Variable;

/**
 * Turns policy text into an Expression tree (recursive descent).
 *
 * <pre>
 * rule       := "RULE" name ":" "IF" or "THEN" outcome string
 * or         := and ("OR" and)*
 * and        := not ("AND" not)*
 * not        := "NOT" not | primary
 * primary    := "(" or ")" | operand [ op operand | "IN" "(" operand ("," operand)* ")" ]
 * operand    := number | string | TRUE | FALSE | variable
 * op         := "=" | "!=" | ">" | ">=" | "<" | "<="
 * outcome    := "VIOLATION" | "WARN" | "ALLOW"
 * </pre>
 */
public class PolicyParser {

    private enum Type { WORD, NUMBER, STRING, OP, LPAREN, RPAREN, COMMA, COLON, EOF }

    private record Token(Type type, String text, int position) {
    }

    private static final Set<String> KEYWORDS =
            Set.of("RULE", "IF", "THEN", "AND", "OR", "NOT", "IN", "TRUE", "FALSE", "VIOLATION", "WARN", "ALLOW");

    private final List<Token> tokens;
    private int index;

    private PolicyParser(String source) {
        this.tokens = lex(source);
    }

    public static PolicyRule parse(String source) {
        if (source == null || source.isBlank()) {
            throw new PolicySyntaxException("Policy text is empty", 0);
        }
        return new PolicyParser(source).rule();
    }

    // ---------- grammar ----------

    private PolicyRule rule() {
        keyword("RULE");
        Token name = expect(Type.WORD, "a rule name");
        if (isKeyword(name)) {
            throw new PolicySyntaxException("'" + name.text() + "' is reserved and cannot be a rule name", name.position());
        }
        expect(Type.COLON, "':' after the rule name");
        keyword("IF");
        Expression condition = or();
        keyword("THEN");
        Token outcomeToken = expect(Type.WORD, "VIOLATION, WARN or ALLOW");
        Outcome outcome;
        try {
            outcome = Outcome.valueOf(outcomeToken.text().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new PolicySyntaxException("Expected VIOLATION, WARN or ALLOW but found '" + outcomeToken.text() + "'",
                    outcomeToken.position());
        }
        Token message = expect(Type.STRING, "a message in double quotes");
        expect(Type.EOF, "end of the policy");
        return new PolicyRule(name.text(), condition, outcome, message.text());
    }

    private Expression or() {
        Expression left = and();
        while (peekKeyword("OR")) {
            next();
            left = new Or(left, and());
        }
        return left;
    }

    private Expression and() {
        Expression left = not();
        while (peekKeyword("AND")) {
            next();
            left = new And(left, not());
        }
        return left;
    }

    private Expression not() {
        if (peekKeyword("NOT")) {
            next();
            return new Not(not());
        }
        return primary();
    }

    private Expression primary() {
        if (peek().type() == Type.LPAREN) {
            next();
            Expression inner = or();
            expect(Type.RPAREN, "a closing ')'");
            return inner;
        }
        Expression left = operand();
        if (peek().type() == Type.OP) {
            String op = next().text();
            return new Comparison(left, op, operand());
        }
        if (peekKeyword("IN")) {
            next();
            expect(Type.LPAREN, "'(' after IN");
            List<Expression> options = new ArrayList<>();
            options.add(operand());
            while (peek().type() == Type.COMMA) {
                next();
                options.add(operand());
            }
            expect(Type.RPAREN, "a closing ')' after the IN list");
            return new In(left, options);
        }
        return left;
    }

    private Expression operand() {
        Token t = next();
        switch (t.type()) {
            case NUMBER:
                return new NumberLiteral(Double.parseDouble(t.text()));
            case STRING:
                return new StringLiteral(t.text());
            case WORD:
                if (t.text().equalsIgnoreCase("TRUE")) {
                    return new BooleanLiteral(true);
                }
                if (t.text().equalsIgnoreCase("FALSE")) {
                    return new BooleanLiteral(false);
                }
                if (isKeyword(t)) {
                    throw new PolicySyntaxException("Unexpected keyword '" + t.text() + "'", t.position());
                }
                return new Variable(t.text());
            default:
                throw new PolicySyntaxException("Expected a value or variable but found " + describe(t), t.position());
        }
    }

    // ---------- token helpers ----------

    private Token peek() {
        return tokens.get(index);
    }

    private Token next() {
        Token t = tokens.get(index);
        if (t.type() != Type.EOF) {
            index++;
        }
        return t;
    }

    private boolean peekKeyword(String word) {
        Token t = peek();
        return t.type() == Type.WORD && t.text().equalsIgnoreCase(word);
    }

    private void keyword(String word) {
        Token t = next();
        if (t.type() != Type.WORD || !t.text().equalsIgnoreCase(word)) {
            throw new PolicySyntaxException("Expected " + word + " but found " + describe(t), t.position());
        }
    }

    private Token expect(Type type, String what) {
        Token t = next();
        if (t.type() != type) {
            throw new PolicySyntaxException("Expected " + what + " but found " + describe(t), t.position());
        }
        return t;
    }

    private static boolean isKeyword(Token t) {
        return KEYWORDS.contains(t.text().toUpperCase());
    }

    private static String describe(Token t) {
        return t.type() == Type.EOF ? "the end of the policy" : "'" + t.text() + "'";
    }

    // ---------- lexer ----------

    private static List<Token> lex(String s) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) {
                    i++;
                }
                out.add(new Token(Type.WORD, s.substring(start, i), start));
            } else if (Character.isDigit(c) || (c == '-' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)))) {
                int start = i++;
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                    i++;
                }
                String text = s.substring(start, i);
                try {
                    Double.parseDouble(text);
                } catch (NumberFormatException e) {
                    throw new PolicySyntaxException("Invalid number '" + text + "'", start);
                }
                out.add(new Token(Type.NUMBER, text, start));
            } else if (c == '"') {
                int start = i++;
                StringBuilder sb = new StringBuilder();
                while (i < s.length() && s.charAt(i) != '"') {
                    sb.append(s.charAt(i++));
                }
                if (i >= s.length()) {
                    throw new PolicySyntaxException("Text in double quotes is not closed", start);
                }
                i++;
                out.add(new Token(Type.STRING, sb.toString(), start));
            } else if (c == '(') {
                out.add(new Token(Type.LPAREN, "(", i++));
            } else if (c == ')') {
                out.add(new Token(Type.RPAREN, ")", i++));
            } else if (c == ',') {
                out.add(new Token(Type.COMMA, ",", i++));
            } else if (c == ':') {
                out.add(new Token(Type.COLON, ":", i++));
            } else if (c == '=') {
                out.add(new Token(Type.OP, "=", i++));
            } else if (c == '!' && i + 1 < s.length() && s.charAt(i + 1) == '=') {
                out.add(new Token(Type.OP, "!=", i));
                i += 2;
            } else if (c == '>' || c == '<') {
                int start = i++;
                if (i < s.length() && s.charAt(i) == '=') {
                    i++;
                }
                out.add(new Token(Type.OP, s.substring(start, i), start));
            } else {
                throw new PolicySyntaxException("Unexpected character '" + c + "'", i);
            }
        }
        out.add(new Token(Type.EOF, "", s.length()));
        return out;
    }
}
