package com.urbantech.smartcity360.flyweight.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * The row stores only the unique (extrinsic) state of a lamp plus the model code. The shared specification
 * for that model is supplied by the flyweight factory when the row is turned into a StreetLight.
 */
@Entity
@Table(name = "street_lights", indexes = {
        @Index(name = "idx_lights_model", columnList = "model"),
        @Index(name = "idx_lights_powered", columnList = "powered_on")})
public class StreetLightEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pos_x", nullable = false)
    private int posX;

    @Column(name = "pos_y", nullable = false)
    private int posY;

    @Column(name = "street_no", nullable = false)
    private int streetNo;

    @Column(nullable = false, length = 30)
    private String model;

    @Column(name = "powered_on", nullable = false)
    private boolean powered = true;

    protected StreetLightEntity() {
    }

    public Long getId() { return id; }
    public int getPosX() { return posX; }
    public int getPosY() { return posY; }
    public int getStreetNo() { return streetNo; }
    public String getModel() { return model; }
    public boolean isPowered() { return powered; }
    public void setPowered(boolean powered) { this.powered = powered; }
}
