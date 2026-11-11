package com.urbantech.smartcity360.chain.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.chain.pattern.CityManagerHandler;
import com.urbantech.smartcity360.chain.pattern.Complaint;
import com.urbantech.smartcity360.chain.pattern.ComplaintChainFactory.HandlerSpec;
import com.urbantech.smartcity360.chain.pattern.ComplaintChainFactory;
import com.urbantech.smartcity360.chain.pattern.ComplaintHandler;
import com.urbantech.smartcity360.chain.pattern.ComplaintStatus;
import com.urbantech.smartcity360.chain.pattern.LocalStaffHandler;
import com.urbantech.smartcity360.chain.pattern.Severity;
import com.urbantech.smartcity360.chain.pattern.SupervisorHandler;
import com.urbantech.smartcity360.chain.persistence.ComplaintEntity;
import com.urbantech.smartcity360.chain.persistence.ComplaintRepository;
import com.urbantech.smartcity360.chain.persistence.HandlerConfigEntity;
import com.urbantech.smartcity360.chain.persistence.HandlerConfigRepository;
import com.urbantech.smartcity360.common.NotFoundException;
import com.urbantech.smartcity360.common.Refs;

@Service
public class ComplaintService {

    private static final String PREFIX = "C";
    private static final List<RoleInfo> ROLES = List.of(
            new RoleInfo(LocalStaffHandler.CODE, "Local Staff"),
            new RoleInfo(SupervisorHandler.CODE, "Supervisor"),
            new RoleInfo(CityManagerHandler.CODE, "City Manager"));
    private static final List<HandlerSpec> DEFAULT_PATH = List.of(
            new HandlerSpec(LocalStaffHandler.CODE, Severity.LOW, true),
            new HandlerSpec(SupervisorHandler.CODE, Severity.MEDIUM, true),
            new HandlerSpec(CityManagerHandler.CODE, Severity.CRITICAL, true));

    private final ComplaintRepository complaints;
    private final HandlerConfigRepository levels;

    public ComplaintService(ComplaintRepository complaints, HandlerConfigRepository levels) {
        this.complaints = complaints;
        this.levels = levels;
    }

    /** Stores the complaint, runs it through the currently saved escalation path, then records the outcome. */
    @Transactional
    public ComplaintView submit(NewComplaint request) {
        ComplaintEntity entity = complaints.save(new ComplaintEntity(request.citizenName().trim(),
                request.category().trim(), request.description().trim(), request.severity()));
        Complaint processed = new Complaint(Refs.format(PREFIX, entity.getId()), entity.getCitizenName(),
                entity.getCategory(), entity.getDescription(), entity.getSeverity());
        buildChain(currentPath()).handle(processed);
        entity.apply(processed);
        return view(complaints.save(entity));
    }

    @Transactional(readOnly = true)
    public List<ComplaintView> list() {
        return complaints.findTop50ByOrderByIdDesc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public ComplaintView get(String ref) {
        return complaints.findById(Refs.parse(PREFIX, ref)).map(this::view)
                .orElseThrow(() -> new NotFoundException("Complaint not found: " + ref));
    }

    @Transactional(readOnly = true)
    public ChainView chain() {
        List<HandlerView> views = currentPath().stream()
                .map(s -> new HandlerView(s.role(), labelOf(s.role()), s.authority(), s.enabled())).toList();
        return new ChainView(views, ROLES);
    }

    @Transactional
    public ChainView updateChain(List<HandlerSpec> newPath) {
        if (newPath == null || newPath.isEmpty()) {
            throw new IllegalArgumentException("The chain needs at least one handler");
        }
        Set<String> seen = new HashSet<>();
        for (HandlerSpec spec : newPath) {
            if (!seen.add(spec.role())) {
                throw new IllegalArgumentException("Each role can appear only once: " + spec.role());
            }
        }
        if (newPath.stream().noneMatch(HandlerSpec::enabled)) {
            throw new IllegalArgumentException("At least one handler must be enabled");
        }
        buildChain(newPath); // rejects unknown roles before anything is saved

        Map<String, HandlerConfigEntity> existing = levels.findAll().stream()
                .collect(Collectors.toMap(HandlerConfigEntity::getRole, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        List<HandlerConfigEntity> keep = new ArrayList<>();
        int order = 0;
        for (HandlerSpec spec : newPath) {
            HandlerConfigEntity row = existing.remove(spec.role());
            if (row == null) {
                row = new HandlerConfigEntity(spec.role());
            }
            row.update(order++, spec.authority(), spec.enabled());
            keep.add(row);
        }
        levels.deleteAll(existing.values());
        levels.saveAll(keep);
        return chain();
    }

    @Transactional(readOnly = true)
    public Stats stats() {
        return new Stats(complaints.count(), complaints.countByStatus(ComplaintStatus.RESOLVED),
                complaints.countByStatus(ComplaintStatus.UNRESOLVED), complaints.countByStatus(ComplaintStatus.OPEN));
    }

    @Transactional
    public void seedIfEmpty() {
        if (levels.count() == 0) {
            int order = 0;
            for (HandlerSpec spec : DEFAULT_PATH) {
                HandlerConfigEntity row = new HandlerConfigEntity(spec.role());
                row.update(order++, spec.authority(), spec.enabled());
                levels.save(row);
            }
        }
        if (complaints.count() == 0) {
            submit(new NewComplaint("Amara Perera", "Street lighting", "Lamp outside number 14 flickers at night", Severity.LOW));
            submit(new NewComplaint("Daniel Fernando", "Waste", "Bins not collected for two weeks on my street", Severity.MEDIUM));
            submit(new NewComplaint("Nimali Silva", "Energy", "Exposed live cable hanging near the school gate", Severity.CRITICAL));
        }
    }

    // ---- internals ----

    private List<HandlerSpec> currentPath() {
        List<HandlerConfigEntity> rows = levels.findAllByOrderBySortOrderAsc();
        if (rows.isEmpty()) {
            return DEFAULT_PATH;
        }
        return rows.stream().map(r -> new HandlerSpec(r.getRole(), r.getAuthority(), r.isEnabled())).toList();
    }

    private static ComplaintHandler buildChain(List<HandlerSpec> path) {
        return ComplaintChainFactory.build(path);
    }

    private static String labelOf(String code) {
        return ROLES.stream().filter(r -> r.code().equals(code)).map(RoleInfo::label).findFirst().orElse(code);
    }

    private ComplaintView view(ComplaintEntity e) {
        List<StepView> steps = e.getHistory().stream()
                .map(s -> new StepView(s.getHandler(), s.getAction(), s.getNote(), s.getOccurredAt())).toList();
        return new ComplaintView(Refs.format(PREFIX, e.getId()), e.getCitizenName(), e.getCategory(), e.getDescription(),
                e.getSeverity(), e.getStatus(), e.getResolvedBy(), e.getCreatedAt(), steps);
    }

    public record NewComplaint(String citizenName, String category, String description, Severity severity) {
    }

    public record StepView(String handler, String action, String note, Instant at) {
    }

    public record ComplaintView(String id, String citizenName, String category, String description, Severity severity,
                                ComplaintStatus status, String resolvedBy, Instant createdAt, List<StepView> history) {
    }

    public record RoleInfo(String code, String label) {
    }

    public record HandlerView(String role, String label, Severity authority, boolean enabled) {
    }

    public record ChainView(List<HandlerView> handlers, List<RoleInfo> availableRoles) {
    }

    public record Stats(long total, long resolved, long unresolved, long open) {
    }
}
