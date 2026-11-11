package com.urbantech.smartcity360.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.urbantech.smartcity360.chain.service.ComplaintService;
import com.urbantech.smartcity360.composite.service.ZoneService;
import com.urbantech.smartcity360.decorator.service.MeterService;
import com.urbantech.smartcity360.flyweight.service.StreetLightService;
import com.urbantech.smartcity360.interpreter.service.PolicyService;

/** Fills empty tables with sample data on start-up. Existing data is never touched. */
@Component
@ConditionalOnProperty(name = "smartcity.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ZoneService zones;
    private final ComplaintService complaints;
    private final StreetLightService lights;
    private final PolicyService policies;
    private final MeterService meters;

    public DataSeeder(ZoneService zones, ComplaintService complaints, StreetLightService lights,
                      PolicyService policies, MeterService meters) {
        this.zones = zones;
        this.complaints = complaints;
        this.lights = lights;
        this.policies = policies;
        this.meters = meters;
    }

    @Override
    public void run(ApplicationArguments args) {
        zones.seedIfEmpty();
        complaints.seedIfEmpty();
        lights.seedIfEmpty();
        policies.seedIfEmpty();
        meters.seedIfEmpty();
        log.info("SmartCity360 is ready: sample data checked, open http://localhost:8080");
    }
}
