package com.leavescheduler.model;

/**
 * Represents organizational and academic hierarchy roles.
 */
public enum Role {
    // Corporate / Organization hierarchy
    ENGINEER("Engineer", 1, false),
    MANAGER("Manager", 2, true),
    BUSINESS_MANAGER("Business Manager", 3, true),
    MANAGING_DIRECTOR("Managing Director", 4, true),

    // College / Academic hierarchy
    LECTURER("Lecturer", 1, false),
    PROFESSOR("Professor", 2, true),
    HOD("Head of the Department", 3, true),
    PRINCIPAL("Principal", 4, true);

    private final String displayName;
    private final int level;
    private final boolean canApprove;

    Role(String displayName, int level, boolean canApprove) {
        this.displayName = displayName;
        this.level = level;
        this.canApprove = canApprove;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getLevel() {
        return level;
    }

    public boolean canApprove() {
        return canApprove;
    }
}
