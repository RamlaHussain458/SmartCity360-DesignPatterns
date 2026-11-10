package com.urbantech.smartcity360.decorator.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/** A registered electricity meter that sends readings to the city platform. */
@Entity
@Table(name = "energy_meters")
public class EnergyMeter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 80)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MeterStatus status = MeterStatus.ONLINE;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt = Instant.now();

    @Version
    private long version;

    protected EnergyMeter() {
    }

    public EnergyMeter(String code, String location, MeterStatus status) {
        this.code = code;
        this.location = location;
        this.status = status;
    }

    public void update(String location, MeterStatus status) {
        this.location = location;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getLocation() { return location; }
    public MeterStatus getStatus() { return status; }
    public Instant getRegisteredAt() { return registeredAt; }
}
