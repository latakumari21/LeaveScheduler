package com.leavescheduler.model;

/**
 * Supported leave categories and their default periodic credit policy.
 */
public enum LeaveType {
    CASUAL("Casual Leave", 6, 12),
    SICK("Sick Leave", 4, 10),
    EARNED("Earned Leave", 5, 30);

    private final String displayName;
    private final int periodicCreditDays;
    private final int maxBalanceDays;

    LeaveType(String displayName, int periodicCreditDays, int maxBalanceDays) {
        this.displayName = displayName;
        this.periodicCreditDays = periodicCreditDays;
        this.maxBalanceDays = maxBalanceDays;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPeriodicCreditDays() {
        return periodicCreditDays;
    }

    public int getMaxBalanceDays() {
        return maxBalanceDays;
    }
}
