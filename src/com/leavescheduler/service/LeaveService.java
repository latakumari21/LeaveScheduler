package com.leavescheduler.service;

import com.leavescheduler.dao.LeaveSchedulerDao;
import com.leavescheduler.model.LeaveApplication;
import com.leavescheduler.model.LeaveStatus;
import com.leavescheduler.model.LeaveType;
import com.leavescheduler.model.User;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Core workflow service: leave application, withdrawal, cancellation,
 * manager approval/rejection, auto-approval, and periodic leave crediting.
 */
public class LeaveService {
    private static final int AUTO_APPROVE_PENDING_HOURS = 48;

    private final Map<String, User> usersByEmail = new LinkedHashMap<>();
    private final List<LeaveApplication> applications = new ArrayList<>();
    private final AtomicInteger appCounter = new AtomicInteger(1001);
    private final HolidayService holidayService;
    private final NotificationService notificationService;
    private LeaveSchedulerDao dao;

    public LeaveService(HolidayService holidayService, NotificationService notificationService) {
        this.holidayService = holidayService;
        this.notificationService = notificationService;
    }

    public void setDao(LeaveSchedulerDao dao) {
        this.dao = dao;
    }

    public void loadExisting(Map<String, User> users, List<LeaveApplication> apps) {
        usersByEmail.clear();
        usersByEmail.putAll(users);
        applications.clear();
        applications.addAll(apps);
        int maxNum = 1000;
        for (LeaveApplication app : apps) {
            if (app.getApplicationId().startsWith("LV-")) {
                try {
                    maxNum = Math.max(maxNum, Integer.parseInt(app.getApplicationId().substring(3)));
                } catch (NumberFormatException ignored) {}
            }
        }
        appCounter.set(maxNum + 1);
    }

    public void registerUser(User user) {
        usersByEmail.put(user.getEmail(), user);
        if (dao != null) {
            try {
                dao.insertUserWithBalances(user);
            } catch (SQLException e) {
                System.out.println("[DB-WARN] Could not save user: " + e.getMessage());
            }
        }
    }

    public void changePassword(User user, String newPassword) {
        user.setPassword(newPassword);
        if (dao != null) {
            try {
                dao.updatePassword(user.getEmail(), newPassword.trim());
            } catch (SQLException e) {
                System.out.println("[DB-WARN] Could not update password in DB: " + e.getMessage());
            }
        }
    }

    public User authenticate(String email, String password) {
        if (email == null || password == null) {
            return null;
        }
        User user = usersByEmail.get(email.trim().toLowerCase());
        if (user != null && user.verifyPassword(password)) {
            return user;
        }
        return null;
    }

    public User findUser(String email) {
        if (email == null) {
            return null;
        }
        return usersByEmail.get(email.trim().toLowerCase());
    }

    public Collection<User> getAllUsers() {
        return usersByEmail.values();
    }

    public List<LeaveApplication> getAllApplications() {
        return applications;
    }

    public List<LeaveApplication> getUserApplications(String email) {
        List<LeaveApplication> result = new ArrayList<>();
        String target = email.toLowerCase();
        for (LeaveApplication app : applications) {
            if (app.getApplicantEmail().equals(target)) {
                result.add(app);
            }
        }
        return result;
    }

    public List<LeaveApplication> getCurrentApplicationsForUser(String email) {
        List<LeaveApplication> result = new ArrayList<>();
        for (LeaveApplication app : getUserApplications(email)) {
            if (app.getStatus() == LeaveStatus.PENDING || app.getStatus().isApproved()) {
                result.add(app);
            }
        }
        return result;
    }

    public List<LeaveApplication> getPendingApprovalsForManager(String managerEmail) {
        List<LeaveApplication> result = new ArrayList<>();
        String target = managerEmail.toLowerCase();
        for (LeaveApplication app : applications) {
            if (app.getSuperiorEmail().equals(target) && app.getStatus() == LeaveStatus.PENDING) {
                result.add(app);
            }
        }
        return result;
    }

    public LeaveApplication applyForLeave(
            User applicant,
            LeaveType leaveType,
            LocalDate fromDate,
            LocalDate toDate,
            String reason,
            String contactAddress,
            String superiorEmail) {
        if (fromDate == null || toDate == null || toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("Invalid date range: To-Date must be on or after From-Date.");
        }
        if (superiorEmail == null || superiorEmail.trim().isEmpty()) {
            throw new IllegalArgumentException("Superior email ID is required.");
        }
        int workingDays = holidayService.calculateWorkingDays(fromDate, toDate);
        if (workingDays <= 0) {
            throw new IllegalArgumentException(
                    "Selected dates contain 0 working days (weekends/public holidays only).");
        }
        int available = applicant.getBalance(leaveType);
        if (workingDays > available) {
            throw new IllegalStateException(
                    "Insufficient " + leaveType.getDisplayName() + " balance. Requested: "
                            + workingDays + " day(s), Available: " + available + " day(s).");
        }

        String appId = "LV-" + appCounter.getAndIncrement();
        LeaveApplication app = new LeaveApplication(
                appId,
                applicant.getEmail(),
                superiorEmail.trim(),
                leaveType,
                fromDate,
                toDate,
                workingDays,
                reason,
                contactAddress,
                LocalDateTime.now());
        applications.add(app);
        persistNewApplication(app);

        String subject = "Leave Application Submitted [" + appId + "]";
        String details = String.format(
                "%s (%s) applied for %s from %s to %s (%d working day(s)). Reason: %s | Contact: %s",
                applicant.getName(), applicant.getEmail(), leaveType.getDisplayName(),
                fromDate, toDate, workingDays, reason, contactAddress);
        notificationService.notifyApplicantAndSuperior(
                applicant.getEmail(), app.getSuperiorEmail(), subject, details);
        return app;
    }

    public void withdrawLeave(User applicant, String applicationId) {
        LeaveApplication app = findApplicationById(applicationId);
        if (app == null || !app.getApplicantEmail().equals(applicant.getEmail())) {
            throw new IllegalArgumentException("Leave application not found for current user.");
        }
        if (app.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING (unapproved) applications can be withdrawn. Current status: "
                            + app.getStatus().getLabel());
        }
        app.updateStatus(LeaveStatus.WITHDRAWN, "Withdrawn by applicant", LocalDateTime.now());
        persistStatusUpdate(app);

        String subject = "Leave Application Withdrawn [" + app.getApplicationId() + "]";
        String details = String.format(
                "%s withdrew leave request %s (%s to %s).",
                applicant.getName(), app.getApplicationId(), app.getFromDate(), app.getToDate());
        notificationService.notifyApplicantAndSuperior(
                applicant.getEmail(), app.getSuperiorEmail(), subject, details);
    }

    public void cancelApprovedLeave(User applicant, String applicationId) {
        LeaveApplication app = findApplicationById(applicationId);
        if (app == null || !app.getApplicantEmail().equals(applicant.getEmail())) {
            throw new IllegalArgumentException("Leave application not found for current user.");
        }
        if (!app.getStatus().isApproved()) {
            throw new IllegalStateException(
                    "Only approved leave can be cancelled. Use Withdraw for pending requests.");
        }
        applicant.creditLeave(app.getLeaveType(), app.getWorkingDays());
        app.updateStatus(LeaveStatus.CANCELLED, "Cancelled by applicant; balance restored", LocalDateTime.now());
        persistBalances(applicant);
        persistStatusUpdate(app);

        String subject = "Approved Leave Cancelled [" + app.getApplicationId() + "]";
        String details = String.format(
                "%s cancelled approved leave %s (%s to %s). %d day(s) credited back.",
                applicant.getName(), app.getApplicationId(), app.getFromDate(), app.getToDate(),
                app.getWorkingDays());
        notificationService.notifyApplicantAndSuperior(
                applicant.getEmail(), app.getSuperiorEmail(), subject, details);
    }

    public void reviewApplication(User manager, String applicationId, boolean approve, String comment) {
        LeaveApplication app = findApplicationById(applicationId);
        if (app == null || !app.getSuperiorEmail().equals(manager.getEmail())) {
            throw new IllegalArgumentException("Application not found in your approval queue.");
        }
        if (app.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalStateException("Application is already " + app.getStatus().getLabel());
        }
        User applicant = findUser(app.getApplicantEmail());
        if (applicant == null) {
            throw new IllegalStateException("Applicant account not found.");
        }

        if (approve) {
            applicant.deductLeave(app.getLeaveType(), app.getWorkingDays());
            app.updateStatus(LeaveStatus.APPROVED, comment, LocalDateTime.now());
            persistBalances(applicant);
        } else {
            app.updateStatus(LeaveStatus.REJECTED, comment, LocalDateTime.now());
        }
        persistStatusUpdate(app);

        String actionWord = approve ? "Approved" : "Rejected";
        String subject = "Leave Application " + actionWord + " [" + app.getApplicationId() + "]";
        String details = String.format(
                "Manager %s %s leave %s for %s (%s to %s, %d day(s)). Comment: %s",
                manager.getName(), actionWord.toLowerCase(), app.getApplicationId(),
                applicant.getName(), app.getFromDate(), app.getToDate(),
                app.getWorkingDays(), comment == null || comment.isEmpty() ? "None" : comment);
        notificationService.notifyApplicantAndSuperior(
                applicant.getEmail(), manager.getEmail(), subject, details);
    }

    /**
     * Automatically approves pending requests older than AUTO_APPROVE_PENDING_HOURS
     * or single-day Casual Leave requests when superior action is overdue.
     */
    public int runAutoApprovalSweep() {
        int count = 0;
        LocalDateTime cutoff = LocalDateTime.now().minusHours(AUTO_APPROVE_PENDING_HOURS);
        for (LeaveApplication app : applications) {
            if (app.getStatus() == LeaveStatus.PENDING && app.getSubmittedAt().isBefore(cutoff)) {
                User applicant = findUser(app.getApplicantEmail());
                if (applicant != null && applicant.getBalance(app.getLeaveType()) >= app.getWorkingDays()) {
                    applicant.deductLeave(app.getLeaveType(), app.getWorkingDays());
                    app.updateStatus(
                            LeaveStatus.AUTO_APPROVED,
                            "Auto-approved after " + AUTO_APPROVE_PENDING_HOURS + "h SLA",
                            LocalDateTime.now());
                    persistBalances(applicant);
                    persistStatusUpdate(app);
                    count++;
                    notificationService.notifyApplicantAndSuperior(
                            applicant.getEmail(),
                            app.getSuperiorEmail(),
                            "Leave Auto-Approved [" + app.getApplicationId() + "]",
                            "Request " + app.getApplicationId() + " (" + app.getFromDate() + " to "
                                    + app.getToDate() + ") was automatically approved per policy.");
                }
            }
        }
        return count;
    }

    /**
     * Periodically credits leave balances for all users as per policy and notifies each user.
     */
    public int runPeriodicLeaveCredit(String periodLabel) {
        int creditedUsers = 0;
        for (User user : usersByEmail.values()) {
            StringBuilder summary = new StringBuilder();
            for (LeaveType type : LeaveType.values()) {
                int added = user.creditLeave(type, type.getPeriodicCreditDays());
                summary.append(type.getDisplayName())
                        .append(": +").append(added)
                        .append(" (Bal: ").append(user.getBalance(type)).append("); ");
            }
            creditedUsers++;
            persistBalances(user);
            notificationService.sendEmail(
                    user.getEmail(),
                    "Periodic Leave Credited (" + periodLabel + ")",
                    "Your periodic leave quota has been credited. " + summary);
        }
        return creditedUsers;
    }

    public LeaveApplication findApplicationById(String applicationId) {
        if (applicationId == null) {
            return null;
        }
        for (LeaveApplication app : applications) {
            if (app.getApplicationId().equalsIgnoreCase(applicationId.trim())) {
                return app;
            }
        }
        return null;
    }

    public void addHistoricalApplication(LeaveApplication historical) {
        applications.add(historical);
        persistNewApplication(historical);
    }

    private void persistNewApplication(LeaveApplication app) {
        if (dao != null) {
            try {
                dao.insertApplication(app);
            } catch (SQLException e) {
                System.out.println("[DB-WARN] Could not save application: " + e.getMessage());
            }
        }
    }

    private void persistStatusUpdate(LeaveApplication app) {
        if (dao != null) {
            try {
                dao.updateApplicationStatus(app);
            } catch (SQLException e) {
                System.out.println("[DB-WARN] Could not update application: " + e.getMessage());
            }
        }
    }

    private void persistBalances(User user) {
        if (dao != null) {
            try {
                dao.updateUserBalances(user);
            } catch (SQLException e) {
                System.out.println("[DB-WARN] Could not update balances: " + e.getMessage());
            }
        }
    }
}
