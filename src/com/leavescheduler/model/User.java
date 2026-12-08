package com.leavescheduler.model;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * Represents an employee or faculty member in the intranet Leave Scheduler.
 */
public class User {
    private final String userId;
    private final String name;
    private final String email;
    private String password;
    private final String department;
    private final Role role;
    private final String superiorEmail;
    private final LocalDate joinDate;
    private final Map<LeaveType, Integer> leaveBalances;

    public User(
            String userId,
            String name,
            String email,
            String password,
            String department,
            Role role,
            String superiorEmail,
            LocalDate joinDate) {
        this.userId = userId;
        this.name = name;
        this.email = email.toLowerCase();
        this.password = password;
        this.department = department;
        this.role = role;
        this.superiorEmail = superiorEmail == null ? "" : superiorEmail.toLowerCase();
        this.joinDate = joinDate;
        this.leaveBalances = new EnumMap<>(LeaveType.class);
        for (LeaveType type : LeaveType.values()) {
            this.leaveBalances.put(type, type.getPeriodicCreditDays());
        }
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public boolean verifyPassword(String candidate) {
        return password.equals(candidate);
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        this.password = newPassword.trim();
    }

    public String getDepartment() {
        return department;
    }

    public Role getRole() {
        return role;
    }

    public String getSuperiorEmail() {
        return superiorEmail;
    }

    public LocalDate getJoinDate() {
        return joinDate;
    }

    public int getBalance(LeaveType type) {
        return leaveBalances.getOrDefault(type, 0);
    }

    public int getTotalEligibleDays() {
        int total = 0;
        for (int days : leaveBalances.values()) {
            total += days;
        }
        return total;
    }

    public void deductLeave(LeaveType type, int days) {
        int current = getBalance(type);
        if (days > current) {
            throw new IllegalStateException("Insufficient " + type.getDisplayName() + " balance.");
        }
        leaveBalances.put(type, current - days);
    }

    public int creditLeave(LeaveType type, int days) {
        int current = getBalance(type);
        int updated = Math.min(type.getMaxBalanceDays(), current + days);
        leaveBalances.put(type, updated);
        return updated - current;
    }
}
