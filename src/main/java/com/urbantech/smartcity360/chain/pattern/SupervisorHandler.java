package com.urbantech.smartcity360.chain.pattern;

public class SupervisorHandler extends ComplaintHandler {
    public static final String CODE = "SUPERVISOR";

    public SupervisorHandler(Severity authority, boolean enabled) {
        super(CODE, "Supervisor", authority, enabled);
    }

    @Override
    protected String resolutionNote(Complaint complaint) {
        return "A supervisor reviewed the case and assigned a response team";
    }
}
