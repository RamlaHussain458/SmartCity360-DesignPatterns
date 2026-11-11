package com.urbantech.smartcity360.flyweight.pattern;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Flyweight factory: guarantees one shared StreetLightType per model. */
public class StreetLightFactory {

    public static final List<String> MODELS = List.of("LED_60W_WARM", "LED_100W_COOL", "SOLAR_40W");

    private final Map<String, StreetLightType> cache = new ConcurrentHashMap<>();
    private final AtomicLong requests = new AtomicLong();

    public StreetLightType getType(String model) {
        requests.incrementAndGet();
        return cache.computeIfAbsent(model, StreetLightFactory::create);
    }

    public int typeCount() {
        return cache.size();
    }

    public long requestCount() {
        return requests.get();
    }

    public List<StreetLightType> types() {
        return new ArrayList<>(cache.values());
    }

    private static StreetLightType create(String model) {
        return switch (model) {
            case "LED_60W_WARM" -> new StreetLightType(model, "Warm white LED for residential streets",
                    60, 7200, 3000, schedule(100, 60, 20));
            case "LED_100W_COOL" -> new StreetLightType(model, "Cool white LED for main roads and junctions",
                    100, 12500, 5000, schedule(100, 80, 50));
            case "SOLAR_40W" -> new StreetLightType(model, "Solar powered LED for parks and cycle paths",
                    40, 4800, 4000, schedule(90, 50, 10));
            default -> throw new IllegalArgumentException("Unknown street light model: " + model
                    + ". Choose one of " + MODELS);
        };
    }

    /** Dusk and dawn at full evening level, deep night at the low level. */
    private static int[] schedule(int evening, int night, int lateNight) {
        int[] s = new int[24];
        for (int h = 0; h < 24; h++) {
            if (h >= 6 && h < 18) {
                s[h] = 0;
            } else if (h >= 18 && h < 23) {
                s[h] = evening;
            } else if (h == 23 || h < 2) {
                s[h] = night;
            } else {
                s[h] = lateNight;
            }
        }
        return s;
    }
}
