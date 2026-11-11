package com.urbantech.smartcity360.chain.pattern;

public class LocalStaffHandler extends ComplaintHandler {
    public static final String CODE = "LOCAL_STAFF";

    public LocalStaffHandler(Severity authority, boolean enabled) {
        super(CODE, "Local Staff", authority, enabled);
    }

    @Override
    protected String resolutionNote(Complaint complaint) {
        return "A local officer handled the " + complaint.getCategory().toLowerCase() + " complaint on site";
    }
}
