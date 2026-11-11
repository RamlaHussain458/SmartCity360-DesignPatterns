package com.urbantech.smartcity360.composite.pattern;

import java.util.List;

/**
 * Component: leaves (buildings) and composites (city, district, street) share this interface,
 * so a command can be sent to any level of the hierarchy without the caller knowing which.
 */
public interface ZoneComponent {

    String getId();

    String getName();

    ZoneType getType();

    /** Current electricity draw in kWh. */
    double reportUsage();

    /** Cuts power below this node; returns how many buildings were switched off. */
    int shutdownPower();

    /** Restores power below this node; returns how many buildings were switched on. */
    int restorePower();

    int buildingCount();

    PowerState getPowerState();

    default List<ZoneComponent> getChildren() {
        return List.of();
    }

    default void add(ZoneComponent child) {
        throw new UnsupportedOperationException(getType() + " cannot contain child zones");
    }

    default void remove(ZoneComponent child) {
        throw new UnsupportedOperationException(getType() + " cannot contain child zones");
    }
}
