package com.urbantech.smartcity360.chain.pattern;

import java.time.Instant;

/** One entry in a complaint's audit trail. */
public record EscalationStep(String handler, String action, String note, Instant at) {
}
