package com.urbantech.smartcity360.chain.pattern;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The request object that travels along the chain. */
public class Complaint {

    private final String id;
    private final String citizenName;
    private final String category;
    private final String description;
    private final Severity severity;
    private final Instant createdAt = Instant.now();
    private final List<EscalationStep> history = new ArrayList<>();
    private ComplaintStatus status = ComplaintStatus.OPEN;
    private String resolvedBy;

    public Complaint(String id, String citizenName, String category, String description, Severity severity) {
        this.id = id;
        this.citizenName = citizenName;
        this.category = category;
        this.description = description;
        this.severity = severity;
    }

    public void addStep(String handler, String action, String note) {
        history.add(new EscalationStep(handler, action, note, Instant.now()));
    }

    public void resolve(String handler) {
        this.status = ComplaintStatus.RESOLVED;
        this.resolvedBy = handler;
    }

    public void markUnresolved() {
        this.status = ComplaintStatus.UNRESOLVED;
    }

    public String getId() { return id; }
    public String getCitizenName() { return citizenName; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public Severity getSeverity() { return severity; }
    public Instant getCreatedAt() { return createdAt; }
    public ComplaintStatus getStatus() { return status; }
    public String getResolvedBy() { return resolvedBy; }
    public List<EscalationStep> getHistory() { return Collections.unmodifiableList(history); }
}
