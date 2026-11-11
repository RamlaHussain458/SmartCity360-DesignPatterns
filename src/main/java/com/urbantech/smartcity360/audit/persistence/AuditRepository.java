package com.urbantech.smartcity360.audit.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<AuditEntry, Long> {

    List<AuditEntry> findTop200ByOrderByIdDesc();
}
