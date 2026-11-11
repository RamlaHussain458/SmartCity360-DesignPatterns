package com.urbantech.smartcity360;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import com.urbantech.smartcity360.flyweight.pattern.StreetLight;
import com.urbantech.smartcity360.flyweight.pattern.StreetLightFactory;

class FlyweightPatternTest {

    @Test
    void manyLightsShareAFewSpecifications() {
        StreetLightFactory factory = new StreetLightFactory();
        List<StreetLight> lights = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            lights.add(new StreetLight(i, i, i, 1, factory.getType(StreetLightFactory.MODELS.get(i % 3)), true));
        }
        assertEquals(3, factory.typeCount());
        assertEquals(10_000, factory.requestCount());
        assertSame(lights.get(0).getType(), lights.get(3).getType());
    }

    @Test
    void behaviourUsesSharedScheduleAndOwnState() {
        StreetLightFactory factory = new StreetLightFactory();
        StreetLight light = new StreetLight(1, 0, 0, 1, factory.getType("LED_60W_WARM"), true);
        assertEquals(100, light.currentBrightness(20));
        assertEquals(0, light.currentBrightness(12));
        light.setOn(false);
        assertEquals(0, light.currentBrightness(20));
    }

    @Test
    void unknownModelsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StreetLightFactory().getType("NOPE"));
    }
}
