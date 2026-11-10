package com.urbantech.smartcity360.decorator.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One reading that was sent through the security pipeline, with the outcome of the transmission. */
@Entity
@Table(name = "meter_readings", indexes = @Index(name = "idx_reading_meter", columnList = "meter_id"))
public class MeterReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meter_id", nullable = false)
    private EnergyMeter meter;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    /** Sum of the kWh values in the payload, when the payload is JSON with a "readings" array. */
    @Column(name = "total_kwh")
    private Double totalKwh;

    @Column(nullable = false, length = 120)
    private String layers;

    @Column(name = "original_bytes", nullable = false)
    private int originalBytes;

    @Column(name = "transmitted_bytes", nullable = false)
    private int transmittedBytes;

    @Column(nullable = false)
    private boolean verified;

    @Column(length = 300)
    private String note;

    @Column(name = "processed_by", nullable = false, length = 30)
    private String processedBy;

    protected MeterReading() {
    }

    public MeterReading(EnergyMeter meter, Double totalKwh, String layers, int originalBytes, int transmittedBytes,
                        boolean verified, String note, String processedBy) {
        this.meter = meter;
        this.totalKwh = totalKwh;
        this.layers = layers;
        this.originalBytes = originalBytes;
        this.transmittedBytes = transmittedBytes;
        this.verified = verified;
        this.note = note;
        this.processedBy = processedBy;
    }

    public Long getId() { return id; }
    public EnergyMeter getMeter() { return meter; }
    public Instant getRecordedAt() { return recordedAt; }
    public Double getTotalKwh() { return totalKwh; }
    public String getLayers() { return layers; }
    public int getOriginalBytes() { return originalBytes; }
    public int getTransmittedBytes() { return transmittedBytes; }
    public boolean isVerified() { return verified; }
    public String getNote() { return note; }
    public String getProcessedBy() { return processedBy; }
}
