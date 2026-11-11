package com.urbantech.smartcity360.audit;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns an API request into a readable audit entry ("Zone shut down", "zone Z3").
 * Requests that only read data, or that are not worth recording (trying a rule, the memory test),
 * are not listed here and return null, so they are not audited.
 */
public final class AuditLabels {

    public record Described(String action, String target) {
    }

    private record Rule(String method, Pattern path, String action, String targetPrefix) {
        Rule(String method, String regex, String action, String targetPrefix) {
            this(method, Pattern.compile(regex), action, targetPrefix);
        }
    }

    private static final List<Rule> RULES = List.of(
            new Rule("POST", "/api/zones/([^/]+)/shutdown", "Zone shut down", "zone "),
            new Rule("POST", "/api/zones/([^/]+)/restore", "Zone power restored", "zone "),
            new Rule("POST", "/api/zones/([^/]+)/children", "Zone or building added", "under zone "),
            new Rule("DELETE", "/api/zones/([^/]+)", "Zone deleted", "zone "),
            new Rule("POST", "/api/complaints", "Complaint submitted", "complaint"),
            new Rule("PUT", "/api/complaints/chain", "Escalation path changed", "escalation path"),
            new Rule("POST", "/api/streetlights/generate", "Street lights added", "street lights"),
            new Rule("POST", "/api/streetlights/power", "Street lights switched in bulk", "street lights"),
            new Rule("POST", "/api/streetlights/([^/]+)/toggle", "Street light switched", "lamp #"),
            new Rule("POST", "/api/policies", "Policy created", "policy"),
            new Rule("PUT", "/api/policies/([^/]+)", "Policy edited", "policy "),
            new Rule("POST", "/api/policies/([^/]+)/toggle", "Policy enabled or disabled", "policy "),
            new Rule("DELETE", "/api/policies/([^/]+)", "Policy deleted", "policy "),
            new Rule("POST", "/api/users", "User created", "user"),
            new Rule("PUT", "/api/users/([^/]+)", "User updated", "user "),
            new Rule("POST", "/api/auth/password", "Password changed", "own account"),
            new Rule("POST", "/api/meters", "Meter registered", "meter"),
            new Rule("PUT", "/api/meters/([^/]+)", "Meter updated", "meter "));

    private AuditLabels() {
    }

    /** Returns null when the request should not be audited. */
    public static Described describe(String method, String path) {
        for (Rule rule : RULES) {
            if (!rule.method().equalsIgnoreCase(method)) {
                continue;
            }
            Matcher m = rule.path().matcher(path);
            if (m.matches()) {
                String target = m.groupCount() > 0 ? rule.targetPrefix() + m.group(1) : rule.targetPrefix();
                return new Described(rule.action(), target);
            }
        }
        return null;
    }
}
