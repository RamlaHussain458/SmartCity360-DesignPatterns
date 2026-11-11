package com.urbantech.smartcity360.audit.web;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.urbantech.smartcity360.audit.service.AuditService.AuditView;
import com.urbantech.smartcity360.audit.service.AuditService;

/** Read-only view of the audit log. Restricted to the City Manager role in {@code SecurityConfig}. */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    @GetMapping
    public List<AuditView> recent() {
        return service.recent();
    }
}
