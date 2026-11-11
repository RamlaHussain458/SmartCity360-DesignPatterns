package com.urbantech.smartcity360.chain.pattern;

/**
 * Handler: each link decides whether it can resolve a complaint (severity within its authority)
 * or must pass it to the next link. The sender only ever talks to the head of the chain.
 */
public abstract class ComplaintHandler {

    private final String code;
    private final String label;
    private final Severity authority;
    private final boolean enabled;
    private ComplaintHandler next;

    protected ComplaintHandler(String code, String label, Severity authority, boolean enabled) {
        this.code = code;
        this.label = label;
        this.authority = authority;
        this.enabled = enabled;
    }

    public ComplaintHandler setNext(ComplaintHandler next) {
        this.next = next;
        return next;
    }

    public final void handle(Complaint complaint) {
        if (!enabled) {
            complaint.addStep(label, "SKIPPED", label + " is switched off, passing the complaint on");
            forward(complaint);
        } else if (complaint.getSeverity().compareTo(authority) <= 0) {
            complaint.resolve(label);
            complaint.addStep(label, "RESOLVED", resolutionNote(complaint));
        } else {
            complaint.addStep(label, "ESCALATED", "Severity " + complaint.getSeverity()
                    + " is above this level's authority (" + authority + ")");
            forward(complaint);
        }
    }

    private void forward(Complaint complaint) {
        if (next != null) {
            next.handle(complaint);
        } else {
            complaint.markUnresolved();
            complaint.addStep(label, "NO_HANDLER", "End of the chain reached without a handler able to resolve it");
        }
    }

    protected abstract String resolutionNote(Complaint complaint);

    public String getCode() { return code; }
    public String getLabel() { return label; }
    public Severity getAuthority() { return authority; }
    public boolean isEnabled() { return enabled; }
}
