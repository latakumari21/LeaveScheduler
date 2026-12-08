package com.leavescheduler.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents a single leave request submitted by a user.
 */
public class LeaveApplication {
    private final String applicationId;
    private final String applicantEmail;
    private final String superiorEmail;
    private final LeaveType leaveType;
    private final LocalDate fromDate;
    private final LocalDate toDate;
    private final int workingDays;
    private final String reason;
    private final String contactAddress;
    private LeaveStatus status;
    private final LocalDateTime submittedAt;
    private LocalDateTime updatedAt;
    private String approverComment;

    public LeaveApplication(
            String applicationId,
            String applicantEmail,
            String superiorEmail,
            LeaveType leaveType,
            LocalDate fromDate,
            LocalDate toDate,
            int workingDays,
            String reason,
            String contactAddress,
            LocalDateTime submittedAt) {
        this.applicationId = applicationId;
        this.applicantEmail = applicantEmail.toLowerCase();
        this.superiorEmail = superiorEmail.toLowerCase();
        this.leaveType = leaveType;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.workingDays = workingDays;
        this.reason = reason;
        this.contactAddress = contactAddress;
        this.status = LeaveStatus.PENDING;
        this.submittedAt = submittedAt;
        this.updatedAt = submittedAt;
        this.approverComment = "";
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getApplicantEmail() {
        return applicantEmail;
    }

    public String getSuperiorEmail() {
        return superiorEmail;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public int getWorkingDays() {
        return workingDays;
    }

    public String getReason() {
        return reason;
    }

    public String getContactAddress() {
        return contactAddress;
    }

    public LeaveStatus getStatus() {
        return status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getApproverComment() {
        return approverComment;
    }

    public void updateStatus(LeaveStatus newStatus, String comment, LocalDateTime timestamp) {
        this.status = newStatus;
        this.approverComment = comment == null ? "" : comment;
        this.updatedAt = timestamp;
    }
}
