package com.urbantech.smartcity360.composite.pattern;

/** Leaf: a single building with its own meter. */
public class Building implements ZoneComponent {

    private final String id;
    private final String name;
    private final double loadKwh;
    private boolean powered;

    public Building(String id, String name, double loadKwh) {
        this(id, name, loadKwh, true);
    }

    public Building(String id, String name, double loadKwh, boolean powered) {
        this.id = id;
        this.name = name;
        this.loadKwh = loadKwh;
        this.powered = powered;
    }

    @Override public String getId() { return id; }
    @Override public String getName() { return name; }
    @Override public ZoneType getType() { return ZoneType.BUILDING; }

    @Override
    public double reportUsage() {
        return powered ? loadKwh : 0.0;
    }

    @Override
    public int shutdownPower() {
        if (!powered) {
            return 0;
        }
        powered = false;
        return 1;
    }

    @Override
    public int restorePower() {
        if (powered) {
            return 0;
        }
        powered = true;
        return 1;
    }

    @Override public int buildingCount() { return 1; }

    @Override
    public PowerState getPowerState() {
        return powered ? PowerState.ON : PowerState.OFF;
    }
}
