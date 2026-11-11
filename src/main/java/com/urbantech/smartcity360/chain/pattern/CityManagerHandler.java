package com.urbantech.smartcity360.chain.pattern;

public class CityManagerHandler extends ComplaintHandler {
    public static final String CODE = "CITY_MANAGER";

    public CityManagerHandler(Severity authority, boolean enabled) {
        super(CODE, "City Manager", authority, enabled);
    }

    @Override
    protected String resolutionNote(Complaint complaint) {
        return "The city manager took ownership and authorised emergency resources";
    }
}
