package com.urbantech.smartcity360.chain.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.urbantech.smartcity360.chain.pattern.Severity;

/** One level of the saved escalation path. The row order defines the order of the chain. */
@Entity
@Table(name = "escalation_levels")
public class HandlerConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String role;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity authority;

    @Column(nullable = false)
    private boolean enabled = true;

    protected HandlerConfigEntity() {
    }

    public HandlerConfigEntity(String role) {
        this.role = role;
    }

    public void update(int sortOrder, Severity authority, boolean enabled) {
        this.sortOrder = sortOrder;
        this.authority = authority;
        this.enabled = enabled;
    }

    public String getRole() { return role; }
    public int getSortOrder() { return sortOrder; }
    public Severity getAuthority() { return authority; }
    public boolean isEnabled() { return enabled; }
}
