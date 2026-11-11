package com.urbantech.smartcity360.chain.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One line of a complaint's audit trail. */
@Entity
@Table(name = "complaint_steps")
public class EscalationStepEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private ComplaintEntity complaint;

    @Column(nullable = false, length = 40)
    private String handler;

    @Column(nullable = false, length = 20)
    private String action;

    @Column(nullable = false, length = 400)
    private String note;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected EscalationStepEntity() {
    }

    EscalationStepEntity(ComplaintEntity complaint, String handler, String action, String note, Instant occurredAt) {
        this.complaint = complaint;
        this.handler = handler;
        this.action = action;
        this.note = note;
        this.occurredAt = occurredAt;
    }

    public String getHandler() { return handler; }
    public String getAction() { return action; }
    public String getNote() { return note; }
    public Instant getOccurredAt() { return occurredAt; }
}
