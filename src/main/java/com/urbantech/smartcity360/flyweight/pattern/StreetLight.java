package com.urbantech.smartcity360.flyweight.pattern;

/**
 * Context object: holds only the unique (extrinsic) state - identity, location and on/off -
 * plus a reference to the shared flyweight.
 */
public class StreetLight {

    private final long id;
    private final int x;
    private final int y;
    private final int streetNo;
    private final StreetLightType type;
    private boolean on;

    public StreetLight(long id, int x, int y, int streetNo, StreetLightType type, boolean on) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.streetNo = streetNo;
        this.type = type;
        this.on = on;
    }

    public long getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getStreetNo() { return streetNo; }
    public StreetLightType getType() { return type; }
    public boolean isOn() { return on; }
    public void setOn(boolean on) { this.on = on; }

    /** Behaviour is delegated to the flyweight; the context supplies its own state. */
    public int currentBrightness(int hour) {
        return on ? type.dimLevelAt(hour) : 0;
    }
}
