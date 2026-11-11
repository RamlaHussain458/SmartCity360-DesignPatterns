package com.urbantech.smartcity360.flyweight.pattern;

/**
 * Deliberately naive design used only by the benchmark: every light carries its own copy of the
 * specification. Shows what memory would look like WITHOUT the Flyweight pattern.
 */
public class HeavyStreetLight {

    private final int id;
    private final int x;
    private final int y;
    private final int streetNo;
    private boolean on;
    private final String model;
    private final String description;
    private final int wattage;
    private final int lumens;
    private final int colorTempK;
    private final int[] dimSchedule;

    public HeavyStreetLight(int id, int x, int y, int streetNo, StreetLightType spec) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.streetNo = streetNo;
        this.on = true;
        this.model = new String(spec.getModel());
        this.description = new String(spec.getDescription());
        this.wattage = spec.getWattage();
        this.lumens = spec.getLumens();
        this.colorTempK = spec.getColorTempK();
        this.dimSchedule = spec.schedule();
    }

    public int getId() { return id; }
    public boolean isOn() { return on; }
}
