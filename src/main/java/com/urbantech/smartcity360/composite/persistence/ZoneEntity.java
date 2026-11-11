package com.urbantech.smartcity360.composite.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.urbantech.smartcity360.composite.pattern.ZoneType;

/** One row per city, district, street or building. Parent links form the tree stored in the table. */
@Entity
@Table(name = "zones", indexes = @Index(name = "idx_zones_parent", columnList = "parent_id"))
public class ZoneEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ZoneType type;

    /** Electricity load; only set for buildings. */
    @Column(name = "load_kwh")
    private Double loadKwh;

    @Column(nullable = false)
    private boolean powered = true;

    @Column(name = "parent_id")
    private Long parentId;

    @Version
    private long version;

    protected ZoneEntity() {
    }

    public ZoneEntity(String name, ZoneType type, Double loadKwh, Long parentId) {
        this.name = name;
        this.type = type;
        this.loadKwh = loadKwh;
        this.parentId = parentId;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public ZoneType getType() { return type; }
    public Double getLoadKwh() { return loadKwh; }
    public boolean isPowered() { return powered; }
    public void setPowered(boolean powered) { this.powered = powered; }
    public Long getParentId() { return parentId; }
}
