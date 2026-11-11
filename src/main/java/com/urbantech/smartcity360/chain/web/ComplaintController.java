package com.urbantech.smartcity360.chain.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

import com.urbantech.smartcity360.chain.pattern.ComplaintChainFactory.HandlerSpec;
import com.urbantech.smartcity360.chain.pattern.Severity;
import com.urbantech.smartcity360.chain.service.ComplaintService.ChainView;
import com.urbantech.smartcity360.chain.service.ComplaintService.ComplaintView;
import com.urbantech.smartcity360.chain.service.ComplaintService.NewComplaint;
import com.urbantech.smartcity360.chain.service.ComplaintService;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService service;

    public ComplaintController(ComplaintService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintView submit(@Valid @RequestBody ComplaintRequest request) {
        return service.submit(new NewComplaint(request.citizenName(), request.category(),
                request.description(), request.severity()));
    }

    @GetMapping
    public List<ComplaintView> list() {
        return service.list();
    }

    @GetMapping("/chain")
    public ChainView chain() {
        return service.chain();
    }

    @PutMapping("/chain")
    public ChainView updateChain(@Valid @RequestBody ChainRequest request) {
        return service.updateChain(request.handlers().stream()
                .map(h -> new HandlerSpec(h.role(), h.authority(), h.enabled())).toList());
    }

    @GetMapping("/{id}")
    public ComplaintView get(@PathVariable String id) {
        return service.get(id);
    }

    public record ComplaintRequest(@NotBlank @Size(max = 80) String citizenName,
                                   @NotBlank @Size(max = 40) String category,
                                   @NotBlank @Size(max = 500) String description,
                                   @NotNull Severity severity) {
    }

    public record HandlerRequest(@NotBlank String role, @NotNull Severity authority, boolean enabled) {
    }

    public record ChainRequest(@NotEmpty @Valid List<HandlerRequest> handlers) {
    }
}
