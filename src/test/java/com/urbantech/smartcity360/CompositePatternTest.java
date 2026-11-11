package com.urbantech.smartcity360;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.urbantech.smartcity360.composite.pattern.Building;
import com.urbantech.smartcity360.composite.pattern.PowerState;
import com.urbantech.smartcity360.composite.pattern.Zone;
import com.urbantech.smartcity360.composite.pattern.ZoneType;

class CompositePatternTest {

    private Zone city;
    private Zone street;

    private void build() {
        city = new Zone("C", "City", ZoneType.CITY);
        Zone district = new Zone("D", "District", ZoneType.DISTRICT);
        street = new Zone("S", "Street", ZoneType.STREET);
        city.add(district);
        district.add(street);
        street.add(new Building("B1", "One", 100));
        street.add(new Building("B2", "Two", 50));
    }

    @Test
    void commandsApplyUniformlyAtAnyLevel() {
        build();
        assertEquals(150.0, city.reportUsage());
        assertEquals(2, city.shutdownPower());
        assertEquals(0.0, city.reportUsage());
        assertEquals(PowerState.OFF, city.getPowerState());
        assertEquals(1, street.getChildren().get(0).restorePower());
        assertEquals(PowerState.PARTIAL, city.getPowerState());
        assertEquals(100.0, city.reportUsage());
    }

    @Test
    void hierarchyRulesAreEnforced() {
        build();
        assertThrows(IllegalArgumentException.class, () -> city.add(new Building("X", "X", 1)));
        assertThrows(UnsupportedOperationException.class, () -> street.getChildren().get(0).add(new Building("Y", "Y", 1)));
    }
}
