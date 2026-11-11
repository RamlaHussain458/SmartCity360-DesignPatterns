package com.urbantech.smartcity360.audit.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/** One line of the audit log: who did what to which thing, when, and whether it worked. */
@Entity
@Table(name = "audit_log", indexes = @Index(name = "idx_audit_time", columnList = "occurred_at"))
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();

    @Column(nullable = false, length = 30)
    private String actor;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(nullable = false, length = 160)
    private String target;

    @Column(name = "http_status", nullable = false)
    private int httpStatus;

    protected AuditEntry() {
    }

    public AuditEntry(String actor, String action, String target, int httpStatus) {
        this.actor = actor;
        this.action = action;
        this.target = target;
        this.httpStatus = httpStatus;
    }

    public Long getId() { return id; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getTarget() { return target; }
    public int getHttpStatus() { return httpStatus; }
}
