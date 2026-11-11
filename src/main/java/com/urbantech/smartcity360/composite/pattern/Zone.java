package com.urbantech.smartcity360.composite.pattern;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Composite: a city, district or street that forwards every command to its children. */
public class Zone implements ZoneComponent {

    private final String id;
    private final String name;
    private final ZoneType type;
    private final List<ZoneComponent> children = new ArrayList<>();

    public Zone(String id, String name, ZoneType type) {
        if (type == ZoneType.BUILDING) {
            throw new IllegalArgumentException("A Zone cannot be of type BUILDING");
        }
        this.id = id;
        this.name = name;
        this.type = type;
    }

    @Override public String getId() { return id; }
    @Override public String getName() { return name; }
    @Override public ZoneType getType() { return type; }

    @Override
    public List<ZoneComponent> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void add(ZoneComponent child) {
        if (child.getType() != type.childType()) {
            throw new IllegalArgumentException(
                    "A " + type + " can only contain " + type.childType() + " nodes, not " + child.getType());
        }
        children.add(child);
    }

    @Override
    public void remove(ZoneComponent child) {
        children.remove(child);
    }

    @Override
    public double reportUsage() {
        return children.stream().mapToDouble(ZoneComponent::reportUsage).sum();
    }

    @Override
    public int shutdownPower() {
        return children.stream().mapToInt(ZoneComponent::shutdownPower).sum();
    }

    @Override
    public int restorePower() {
        return children.stream().mapToInt(ZoneComponent::restorePower).sum();
    }

    @Override
    public int buildingCount() {
        return children.stream().mapToInt(ZoneComponent::buildingCount).sum();
    }

    @Override
    public PowerState getPowerState() {
        boolean anyOn = false;
        boolean anyOff = false;
        for (ZoneComponent child : children) {
            if (child.buildingCount() == 0) {
                continue;
            }
            PowerState state = child.getPowerState();
            anyOn |= state != PowerState.OFF;
            anyOff |= state != PowerState.ON;
        }
        if (anyOn && anyOff) {
            return PowerState.PARTIAL;
        }
        return anyOff ? PowerState.OFF : PowerState.ON;
    }
}
