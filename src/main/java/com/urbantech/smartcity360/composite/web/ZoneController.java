package com.urbantech.smartcity360.composite.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.composite.service.ZoneService.OperationResult;
import com.urbantech.smartcity360.composite.service.ZoneService.ZoneDto;
import com.urbantech.smartcity360.composite.service.ZoneService;

@RestController
@RequestMapping("/api/zones")
public class ZoneController {

    private final ZoneService service;

    public ZoneController(ZoneService service) {
        this.service = service;
    }

    @GetMapping("/tree")
    public ZoneDto tree() {
        return service.tree();
    }

    @GetMapping("/{id}")
    public ZoneDto get(@PathVariable String id) {
        return service.get(id);
    }

    @GetMapping("/{id}/usage")
    public OperationResult usage(@PathVariable String id) {
        return service.usage(id);
    }

    @PostMapping("/{id}/shutdown")
    public OperationResult shutdown(@PathVariable String id) {
        return service.shutdown(id);
    }

    @PostMapping("/{id}/restore")
    public OperationResult restore(@PathVariable String id) {
        return service.restore(id);
    }

    @PostMapping("/{id}/children")
    @ResponseStatus(HttpStatus.CREATED)
    public ZoneDto addChild(@PathVariable String id, @Valid @RequestBody AddChildRequest request) {
        return service.addChild(id, request.name(), request.loadKwh());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    public record AddChildRequest(@NotBlank @Size(max = 60) String name, Double loadKwh) {
    }
}
