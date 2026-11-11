package com.urbantech.smartcity360.interpreter.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/** A stored policy. The rule text is the source of truth; it is parsed into an expression tree when needed. */
@Entity
@Table(name = "policies")
public class PolicyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(nullable = false, length = 2000)
    private String dsl;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    private long version;

    protected PolicyEntity() {
    }

    public PolicyEntity(String name, String dsl) {
        this.name = name;
        this.dsl = dsl;
    }

    public void rewrite(String name, String dsl) {
        this.name = name;
        this.dsl = dsl;
        this.updatedAt = Instant.now();
    }

    public void toggle() {
        this.enabled = !enabled;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDsl() { return dsl; }
    public boolean isEnabled() { return enabled; }
    public Instant getUpdatedAt() { return updatedAt; }
}
