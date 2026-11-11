package com.urbantech.smartcity360.flyweight.pattern;

/**
 * Flyweight: immutable, shared (intrinsic) state. Every light of the same model points at ONE instance
 * holding the hardware specification and the dimming schedule.
 */
public final class StreetLightType {

    private final String model;
    private final String description;
    private final int wattage;
    private final int lumens;
    private final int colorTempK;
    private final int[] dimSchedule; // brightness percent for each hour of the day

    StreetLightType(String model, String description, int wattage, int lumens, int colorTempK, int[] dimSchedule) {
        if (dimSchedule.length != 24) {
            throw new IllegalArgumentException("A dimming schedule needs 24 hourly values");
        }
        this.model = model;
        this.description = description;
        this.wattage = wattage;
        this.lumens = lumens;
        this.colorTempK = colorTempK;
        this.dimSchedule = dimSchedule.clone();
    }

    public String getModel() { return model; }
    public String getDescription() { return description; }
    public int getWattage() { return wattage; }
    public int getLumens() { return lumens; }
    public int getColorTempK() { return colorTempK; }

    public int dimLevelAt(int hour) {
        return dimSchedule[Math.floorMod(hour, 24)];
    }

    public int[] schedule() {
        return dimSchedule.clone();
    }
}
