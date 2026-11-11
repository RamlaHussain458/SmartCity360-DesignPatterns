package com.urbantech.smartcity360.flyweight.web;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.flyweight.service.StreetLightService.Benchmark;
import com.urbantech.smartcity360.flyweight.service.StreetLightService.LightPage;
import com.urbantech.smartcity360.flyweight.service.StreetLightService.LightView;
import com.urbantech.smartcity360.flyweight.service.StreetLightService.Stats;
import com.urbantech.smartcity360.flyweight.service.StreetLightService.TypeView;
import com.urbantech.smartcity360.flyweight.service.StreetLightService;

@RestController
@RequestMapping("/api/streetlights")
public class StreetLightController {

    private final StreetLightService service;

    public StreetLightController(StreetLightService service) {
        this.service = service;
    }

    @GetMapping
    public LightPage page(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "15") int size,
                          @RequestParam(required = false) String model,
                          @RequestParam(required = false) Boolean on) {
        return service.page(page, size, model, on);
    }

    @GetMapping("/stats")
    public Stats stats() {
        return service.stats();
    }

    @GetMapping("/types")
    public List<TypeView> types() {
        return service.types();
    }

    @PostMapping("/generate")
    public Map<String, Object> generate(@RequestBody GenerateRequest request) {
        int added = service.generate(request.count(), request.model());
        return Map.of("added", added, "total", service.stats().totalLights());
    }

    @PostMapping("/{id}/toggle")
    public LightView toggle(@PathVariable long id) {
        return service.toggle(id);
    }

    @PostMapping("/power")
    public Map<String, Object> power(@RequestBody PowerRequest request) {
        return Map.of("updated", service.setAll(request.on()), "on", request.on());
    }

    @PostMapping("/benchmark")
    public Benchmark benchmark(@RequestBody BenchmarkRequest request) {
        return service.benchmark(request.count());
    }

    public record GenerateRequest(int count, String model) {
    }

    public record PowerRequest(boolean on) {
    }

    public record BenchmarkRequest(int count) {
    }
}
