package com.urbantech.smartcity360;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import org.junit.jupiter.api.Test;

import com.urbantech.smartcity360.chain.pattern.Complaint;
import com.urbantech.smartcity360.chain.pattern.ComplaintChainFactory.HandlerSpec;
import com.urbantech.smartcity360.chain.pattern.ComplaintChainFactory;
import com.urbantech.smartcity360.chain.pattern.ComplaintHandler;
import com.urbantech.smartcity360.chain.pattern.ComplaintStatus;
import com.urbantech.smartcity360.chain.pattern.Severity;

class ChainPatternTest {

    private static Complaint complaint(Severity severity) {
        return new Complaint("T", "Tester", "Waste", "Test", severity);
    }

    private final ComplaintHandler full = ComplaintChainFactory.build(List.of(
            new HandlerSpec("LOCAL_STAFF", Severity.LOW, true),
            new HandlerSpec("SUPERVISOR", Severity.MEDIUM, true),
            new HandlerSpec("CITY_MANAGER", Severity.CRITICAL, true)));

    @Test
    void complaintsEscalateOnlyAsFarAsNeeded() {
        Complaint low = complaint(Severity.LOW);
        Complaint medium = complaint(Severity.MEDIUM);
        Complaint critical = complaint(Severity.CRITICAL);
        full.handle(low);
        full.handle(medium);
        full.handle(critical);
        assertEquals("Local Staff", low.getResolvedBy());
        assertEquals(1, low.getHistory().size());
        assertEquals("Supervisor", medium.getResolvedBy());
        assertEquals("City Manager", critical.getResolvedBy());
        assertEquals(3, critical.getHistory().size());
    }

    @Test
    void theChainCanBeRebuiltWithoutChangingHandlers() {
        ComplaintHandler noSupervisor = ComplaintChainFactory.build(List.of(
                new HandlerSpec("LOCAL_STAFF", Severity.LOW, true),
                new HandlerSpec("CITY_MANAGER", Severity.CRITICAL, true)));
        Complaint medium = complaint(Severity.MEDIUM);
        noSupervisor.handle(medium);
        assertEquals("City Manager", medium.getResolvedBy());
    }

    @Test
    void anUnhandledComplaintIsMarkedUnresolved() {
        ComplaintHandler weak = ComplaintChainFactory.build(List.of(new HandlerSpec("LOCAL_STAFF", Severity.LOW, true)));
        Complaint high = complaint(Severity.HIGH);
        weak.handle(high);
        assertEquals(ComplaintStatus.UNRESOLVED, high.getStatus());
    }
}
