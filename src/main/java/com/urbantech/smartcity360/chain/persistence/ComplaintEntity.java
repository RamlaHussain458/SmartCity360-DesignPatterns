package com.urbantech.smartcity360.chain.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

import com.urbantech.smartcity360.chain.pattern.Complaint;
import com.urbantech.smartcity360.chain.pattern.ComplaintStatus;
import com.urbantech.smartcity360.chain.pattern.Severity;

@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaints_created", columnList = "created_at"),
        @Index(name = "idx_complaints_status", columnList = "status")})
public class ComplaintEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "citizen_name", nullable = false, length = 80)
    private String citizenName;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @Column(name = "resolved_by", length = 40)
    private String resolvedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<EscalationStepEntity> history = new ArrayList<>();

    protected ComplaintEntity() {
    }

    public ComplaintEntity(String citizenName, String category, String description, Severity severity) {
        this.citizenName = citizenName;
        this.category = category;
        this.description = description;
        this.severity = severity;
    }

    /** Copies the outcome of running the chain (status, resolver and every step) onto this row. */
    public void apply(Complaint processed) {
        this.status = processed.getStatus();
        this.resolvedBy = processed.getResolvedBy();
        processed.getHistory().forEach(step ->
                history.add(new EscalationStepEntity(this, step.handler(), step.action(), step.note(), step.at())));
    }

    public Long getId() { return id; }
    public String getCitizenName() { return citizenName; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public Severity getSeverity() { return severity; }
    public ComplaintStatus getStatus() { return status; }
    public String getResolvedBy() { return resolvedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public List<EscalationStepEntity> getHistory() { return history; }
}
