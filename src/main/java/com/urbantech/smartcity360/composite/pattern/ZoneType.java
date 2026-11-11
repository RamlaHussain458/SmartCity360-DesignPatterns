package com.urbantech.smartcity360.composite.pattern;

public enum ZoneType {
    CITY, DISTRICT, STREET, BUILDING;

    /** The only type of node that may be added beneath this one. */
    public ZoneType childType() {
        return switch (this) {
            case CITY -> DISTRICT;
            case DISTRICT -> STREET;
            case STREET -> BUILDING;
            case BUILDING -> throw new UnsupportedOperationException("Buildings cannot contain other zones");
        };
    }
}
