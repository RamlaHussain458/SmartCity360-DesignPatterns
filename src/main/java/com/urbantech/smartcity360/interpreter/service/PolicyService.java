package com.urbantech.smartcity360.interpreter.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.common.BadRequestException;
import com.urbantech.smartcity360.common.NotFoundException;
import com.urbantech.smartcity360.common.Refs;
import com.urbantech.smartcity360.interpreter.pattern.Context;
import com.urbantech.smartcity360.interpreter.pattern.EvaluationException;
import com.urbantech.smartcity360.interpreter.pattern.Outcome;
import com.urbantech.smartcity360.interpreter.pattern.PolicyParser;
import com.urbantech.smartcity360.interpreter.pattern.PolicyRule;
import com.urbantech.smartcity360.interpreter.pattern.PolicySyntaxException;
import com.urbantech.smartcity360.interpreter.persistence.PolicyEntity;
import com.urbantech.smartcity360.interpreter.persistence.PolicyRepository;

/**
 * Policies are stored as rule text. Changing a policy in the database (through the API) changes behaviour on
 * the very next evaluation, with no restart or redeploy.
 */
@Service
public class PolicyService {

    private static final String PREFIX = "P";

    private final PolicyRepository policies;
    /** Parsed rules, reused until a policy's text changes. */
    private final Map<Long, ParsedRule> parsed = new ConcurrentHashMap<>();

    public PolicyService(PolicyRepository policies) {
        this.policies = policies;
    }

    @Transactional(readOnly = true)
    public List<PolicyView> list() {
        return policies.findAllByOrderByIdAsc().stream().map(this::view).toList();
    }

    @Transactional
    public PolicyView create(String dsl) {
        PolicyRule rule = PolicyParser.parse(dsl);
        ensureNameFree(rule.name(), null);
        return view(policies.save(new PolicyEntity(rule.name(), dsl.trim())));
    }

    @Transactional
    public PolicyView update(String ref, String dsl) {
        PolicyEntity entity = find(ref);
        PolicyRule rule = PolicyParser.parse(dsl);
        ensureNameFree(rule.name(), entity.getId());
        entity.rewrite(rule.name(), dsl.trim());
        return view(policies.save(entity));
    }

    @Transactional
    public PolicyView toggle(String ref) {
        PolicyEntity entity = find(ref);
        entity.toggle();
        return view(policies.save(entity));
    }

    @Transactional
    public void delete(String ref) {
        PolicyEntity entity = find(ref);
        policies.delete(entity);
        parsed.remove(entity.getId());
    }

    public Validation validate(String dsl) {
        try {
            PolicyRule rule = PolicyParser.parse(dsl);
            return new Validation(true, null, null, rule.name(), rule.outcome(), rule.condition().tree(""));
        } catch (PolicySyntaxException e) {
            return new Validation(false, e.getMessage(), e.getPosition(), null, null, null);
        }
    }

    @Transactional(readOnly = true)
    public EvaluationReport evaluate(Map<String, Object> facts) {
        Context context = new Context(facts);
        List<RuleResult> results = new ArrayList<>();
        for (PolicyEntity p : policies.findAllByOrderByIdAsc()) {
            if (!p.isEnabled()) {
                continue;
            }
            String id = Refs.format(PREFIX, p.getId());
            try {
                PolicyRule rule = ruleOf(p);
                boolean matched = rule.matches(context);
                results.add(new RuleResult(id, rule.name(), matched ? "MATCHED" : "NOT_MATCHED",
                        matched ? rule.outcome() : null, matched ? rule.message() : null, null));
            } catch (EvaluationException | PolicySyntaxException e) {
                results.add(new RuleResult(id, p.getName(), "SKIPPED", null, null, e.getMessage()));
            }
        }
        long violations = results.stream().filter(r -> r.outcome() == Outcome.VIOLATION).count();
        long warnings = results.stream().filter(r -> r.outcome() == Outcome.WARN).count();
        return new EvaluationReport(results, violations, warnings);
    }

    @Transactional(readOnly = true)
    public int count() {
        return (int) policies.count();
    }

    @Transactional
    public void seedIfEmpty() {
        if (policies.count() > 0) {
            return;
        }
        create("RULE night_noise_limit: IF zone = \"residential\" AND (hour >= 22 OR hour < 6) AND noise_db > 55 "
                + "THEN VIOLATION \"Noise above 55 dB in residential zones at night\"");
        create("RULE day_noise_limit: IF zone = \"residential\" AND hour >= 6 AND hour < 22 AND noise_db > 70 "
                + "THEN VIOLATION \"Noise above 70 dB in residential zones during the day\"");
        create("RULE school_zone_parking: IF zone = \"school\" AND hour >= 7 AND hour < 16 "
                + "AND day IN (\"Mon\", \"Tue\", \"Wed\", \"Thu\", \"Fri\") AND parked_minutes > 5 "
                + "THEN VIOLATION \"No parking beyond 5 minutes at schools on school days\"");
        create("RULE commercial_parking_limit: IF zone = \"commercial\" AND parked_minutes > 120 "
                + "THEN WARN \"Parking exceeds the 2 hour limit in commercial areas\"");
        create("RULE delivery_loading_window: IF vehicle_type = \"delivery\" AND zone = \"commercial\" "
                + "AND hour >= 6 AND hour < 10 THEN ALLOW \"Delivery vehicles may use loading bays before 10:00\"");
    }

    // ---- internals ----

    private PolicyEntity find(String ref) {
        return policies.findById(Refs.parse(PREFIX, ref)).orElseThrow(() -> new NotFoundException("Policy not found: " + ref));
    }

    private void ensureNameFree(String name, Long ignoreId) {
        boolean taken = policies.findByNameIgnoreCase(name)
                .filter(p -> ignoreId == null || !p.getId().equals(ignoreId)).isPresent();
        if (taken) {
            throw new BadRequestException("A policy named '" + name + "' already exists");
        }
    }

    private PolicyRule ruleOf(PolicyEntity entity) {
        ParsedRule cached = parsed.get(entity.getId());
        if (cached != null && cached.dsl().equals(entity.getDsl())) {
            return cached.rule();
        }
        PolicyRule rule = PolicyParser.parse(entity.getDsl());
        parsed.put(entity.getId(), new ParsedRule(entity.getDsl(), rule));
        return rule;
    }

    private PolicyView view(PolicyEntity e) {
        String id = Refs.format(PREFIX, e.getId());
        try {
            PolicyRule rule = ruleOf(e);
            return new PolicyView(id, rule.name(), e.getDsl(), rule.outcome(), rule.message(), e.isEnabled(),
                    e.getUpdatedAt(), rule.condition().tree(""));
        } catch (PolicySyntaxException ex) {
            return new PolicyView(id, e.getName(), e.getDsl(), null, "This stored policy can no longer be read", e.isEnabled(),
                    e.getUpdatedAt(), "Invalid: " + ex.getMessage());
        }
    }

    private record ParsedRule(String dsl, PolicyRule rule) {
    }

    public record PolicyView(String id, String name, String dsl, Outcome outcome, String message,
                             boolean enabled, Instant updatedAt, String tree) {
    }

    public record Validation(boolean valid, String error, Integer position, String name, Outcome outcome, String tree) {
    }

    public record RuleResult(String policyId, String name, String status, Outcome outcome, String message, String detail) {
    }

    public record EvaluationReport(List<RuleResult> results, long violations, long warnings) {
    }
}
