package com.urbantech.smartcity360.audit.service;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.audit.persistence.AuditEntry;
import com.urbantech.smartcity360.audit.persistence.AuditRepository;

@Service
public class AuditService {

    private final AuditRepository entries;

    public AuditService(AuditRepository entries) {
        this.entries = entries;
    }

    @Transactional
    public void record(String actor, String action, String target, int httpStatus) {
        entries.save(new AuditEntry(actor, action, target, httpStatus));
    }

    @Transactional(readOnly = true)
    public List<AuditView> recent() {
        return entries.findTop200ByOrderByIdDesc().stream()
                .map(e -> new AuditView(e.getId(), e.getOccurredAt(), e.getActor(), e.getAction(), e.getTarget(),
                        e.getHttpStatus()))
                .toList();
    }

    public record AuditView(long id, Instant occurredAt, String actor, String action, String target, int httpStatus) {
    }
}
