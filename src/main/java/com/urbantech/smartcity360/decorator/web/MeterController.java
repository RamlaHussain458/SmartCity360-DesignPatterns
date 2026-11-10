package com.urbantech.smartcity360.decorator.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.decorator.service.MeterService.MeterView;
import com.urbantech.smartcity360.decorator.service.MeterService.ReadingView;
import com.urbantech.smartcity360.decorator.service.MeterService.RegisterMeter;
import com.urbantech.smartcity360.decorator.service.MeterService.UpdateMeter;
import com.urbantech.smartcity360.decorator.service.MeterService;

@RestController
@RequestMapping("/api/meters")
public class MeterController {

    private final MeterService service;

    public MeterController(MeterService service) {
        this.service = service;
    }

    @GetMapping
    public List<MeterView> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MeterView register(@Valid @RequestBody RegisterMeter request) {
        return service.register(request);
    }

    @PutMapping("/{id}")
    public MeterView update(@PathVariable long id, @Valid @RequestBody UpdateMeter request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}/readings")
    public List<ReadingView> readings(@PathVariable long id) {
        return service.readings(id);
    }
}
