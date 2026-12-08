package com.leavescheduler.model;

/**
 * Lifecycle states of a leave application.
 */
public enum LeaveStatus {
    PENDING("Pending Approval"),
    APPROVED("Approved"),
    AUTO_APPROVED("Auto-Approved"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn"),
    CANCELLED("Cancelled");

    private final String label;

    LeaveStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isApproved() {
        return this == APPROVED || this == AUTO_APPROVED;
    }
}
