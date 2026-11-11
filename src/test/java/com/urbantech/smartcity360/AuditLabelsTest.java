package com.urbantech.smartcity360;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

import com.urbantech.smartcity360.audit.AuditLabels.Described;
import com.urbantech.smartcity360.audit.AuditLabels;

class AuditLabelsTest {

    @Test
    void changesAreDescribedInPlainWords() {
        Described shutdown = AuditLabels.describe("POST", "/api/zones/Z3/shutdown");
        assertNotNull(shutdown);
        assertEquals("Zone shut down", shutdown.action());
        assertEquals("zone Z3", shutdown.target());
        assertEquals("Zone deleted", AuditLabels.describe("DELETE", "/api/zones/Z9").action());
        assertEquals("policy 7", AuditLabels.describe("POST", "/api/policies/7/toggle").target());
        assertEquals("lamp #12", AuditLabels.describe("POST", "/api/streetlights/12/toggle").target());
        assertEquals("Meter registered", AuditLabels.describe("post", "/api/meters").action());
    }

    @Test
    void readsAndTrialRunsAreNotAudited() {
        assertNull(AuditLabels.describe("GET", "/api/zones/tree"));
        assertNull(AuditLabels.describe("POST", "/api/policies/validate"));
        assertNull(AuditLabels.describe("POST", "/api/policies/evaluate"));
        assertNull(AuditLabels.describe("POST", "/api/streams/process"));
        assertNull(AuditLabels.describe("POST", "/api/streetlights/benchmark"));
    }
}
