package com.urbantech.smartcity360.dashboard;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.chain.service.ComplaintService;
import com.urbantech.smartcity360.composite.service.ZoneService;
import com.urbantech.smartcity360.decorator.service.MeterService;
import com.urbantech.smartcity360.flyweight.service.StreetLightService;
import com.urbantech.smartcity360.interpreter.service.PolicyService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final ZoneService zones;
    private final ComplaintService complaints;
    private final StreetLightService lights;
    private final PolicyService policies;
    private final MeterService meters;

    public DashboardController(ZoneService zones, ComplaintService complaints,
                               StreetLightService lights, PolicyService policies, MeterService meters) {
        this.zones = zones;
        this.complaints = complaints;
        this.lights = lights;
        this.policies = policies;
        this.meters = meters;
    }

    @GetMapping
    public Map<String, Object> summary() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("zones", zones.summary());
        out.put("complaints", complaints.stats());
        out.put("streetLights", lights.stats());
        out.put("meters", meters.stats());
        out.put("policies", Map.of("total", policies.count()));
        return out;
    }
}
