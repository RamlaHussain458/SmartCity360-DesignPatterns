package com.urbantech.smartcity360;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Map;
import org.junit.jupiter.api.Test;

import com.urbantech.smartcity360.interpreter.pattern.Context;
import com.urbantech.smartcity360.interpreter.pattern.EvaluationException;
import com.urbantech.smartcity360.interpreter.pattern.PolicyParser;
import com.urbantech.smartcity360.interpreter.pattern.PolicyRule;
import com.urbantech.smartcity360.interpreter.pattern.PolicySyntaxException;

class InterpreterPatternTest {

    private static final String NOISE = "RULE night_noise: IF zone = \"residential\" AND (hour >= 22 OR hour < 6) "
            + "AND noise_db > 55 THEN VIOLATION \"Too loud\"";

    @Test
    void ruleMatchesOnlyWhenConditionHolds() {
        PolicyRule rule = PolicyParser.parse(NOISE);
        assertTrue(rule.matches(new Context(Map.of("zone", "Residential", "hour", 23, "noise_db", 60.5))));
        assertFalse(rule.matches(new Context(Map.of("zone", "residential", "hour", 12, "noise_db", 80))));
    }

    @Test
    void listsAndNegationWork() {
        PolicyRule rule = PolicyParser.parse("RULE weekend: IF day IN (\"Sat\", \"Sun\") AND NOT vip THEN WARN \"x\"");
        assertTrue(rule.matches(new Context(Map.of("day", "sun", "vip", false))));
        assertFalse(rule.matches(new Context(Map.of("day", "Mon", "vip", false))));
    }

    @Test
    void missingFactsAreReported() {
        PolicyRule rule = PolicyParser.parse(NOISE);
        assertThrows(EvaluationException.class, () -> rule.matches(new Context(Map.of("zone", "residential"))));
    }

    @Test
    void syntaxErrorsReportTheirPosition() {
        PolicySyntaxException ex = assertThrows(PolicySyntaxException.class,
                () -> PolicyParser.parse("RULE x: IF a > THEN WARN \"m\""));
        assertTrue(ex.getPosition() > 0);
    }
}
