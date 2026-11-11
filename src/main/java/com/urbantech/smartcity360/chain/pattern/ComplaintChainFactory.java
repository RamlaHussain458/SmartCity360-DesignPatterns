package com.urbantech.smartcity360.chain.pattern;

import java.util.List;

/** Builds a handler chain from a configuration, so escalation paths can change at runtime. */
public final class ComplaintChainFactory {

    private ComplaintChainFactory() {
    }

    public record HandlerSpec(String role, Severity authority, boolean enabled) {
    }

    public static ComplaintHandler build(List<HandlerSpec> specs) {
        if (specs == null || specs.isEmpty()) {
            throw new IllegalArgumentException("The chain needs at least one handler");
        }
        ComplaintHandler head = null;
        ComplaintHandler tail = null;
        for (HandlerSpec spec : specs) {
            ComplaintHandler handler = create(spec);
            if (head == null) {
                head = handler;
            } else {
                tail.setNext(handler);
            }
            tail = handler;
        }
        return head;
    }

    public static ComplaintHandler create(HandlerSpec spec) {
        return switch (spec.role()) {
            case LocalStaffHandler.CODE -> new LocalStaffHandler(spec.authority(), spec.enabled());
            case SupervisorHandler.CODE -> new SupervisorHandler(spec.authority(), spec.enabled());
            case CityManagerHandler.CODE -> new CityManagerHandler(spec.authority(), spec.enabled());
            default -> throw new IllegalArgumentException("Unknown handler role: " + spec.role());
        };
    }
}
