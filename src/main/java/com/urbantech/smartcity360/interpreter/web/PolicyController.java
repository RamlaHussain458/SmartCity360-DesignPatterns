package com.urbantech.smartcity360.interpreter.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.interpreter.service.PolicyService.EvaluationReport;
import com.urbantech.smartcity360.interpreter.service.PolicyService.PolicyView;
import com.urbantech.smartcity360.interpreter.service.PolicyService.Validation;
import com.urbantech.smartcity360.interpreter.service.PolicyService;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyService service;

    public PolicyController(PolicyService service) {
        this.service = service;
    }

    @GetMapping
    public List<PolicyView> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PolicyView create(@Valid @RequestBody PolicyRequest request) {
        return service.create(request.dsl());
    }

    @PutMapping("/{id}")
    public PolicyView update(@PathVariable String id, @Valid @RequestBody PolicyRequest request) {
        return service.update(id, request.dsl());
    }

    @PostMapping("/{id}/toggle")
    public PolicyView toggle(@PathVariable String id) {
        return service.toggle(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    @PostMapping("/validate")
    public Validation validate(@Valid @RequestBody PolicyRequest request) {
        return service.validate(request.dsl());
    }

    @PostMapping("/evaluate")
    public EvaluationReport evaluate(@Valid @RequestBody EvaluateRequest request) {
        return service.evaluate(request.context());
    }

    public record PolicyRequest(@NotBlank @Size(max = 2000) String dsl) {
    }

    public record EvaluateRequest(@NotNull Map<String, Object> context) {
    }
}
