package com.leavescheduler.cli;

import com.leavescheduler.dao.DatabaseConfig;
import com.leavescheduler.dao.LeaveSchedulerDao;
import com.leavescheduler.model.LeaveApplication;
import com.leavescheduler.model.LeaveType;
import com.leavescheduler.model.Role;
import com.leavescheduler.model.User;
import com.leavescheduler.service.HolidayService;
import com.leavescheduler.service.LeaveService;
import com.leavescheduler.service.NotificationService;
import com.leavescheduler.service.ReportService;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Command-line Intranet Leave Scheduler Application (Eclipse Java Project).
 */
public class LeaveSchedulerApp {
    private static final Scanner SCANNER = new Scanner(System.in);

    private final HolidayService holidayService = new HolidayService();
    private final NotificationService notificationService = new NotificationService();
    private final LeaveService leaveService = new LeaveService(holidayService, notificationService);
    private final ReportService reportService = new ReportService(leaveService);

    public static void main(String[] args) {
        LeaveSchedulerApp app = new LeaveSchedulerApp();
        app.initializeStorage();
        app.start();
    }

    private void initializeStorage() {
        DatabaseConfig dbConfig = new DatabaseConfig();
        if (dbConfig.testConnection()) {
            LeaveSchedulerDao dao = new LeaveSchedulerDao(dbConfig);
            try {
                dao.ensureTablesExist();
                holidayService.setDao(dao);
                notificationService.setDao(dao);
                leaveService.setDao(dao);

                Map<String, User> users = dao.loadUsers();
                holidayService.loadExisting(dao.loadHolidays());
                leaveService.loadExisting(users, dao.loadApplications());
                notificationService.loadExisting(dao.loadNotifications());

                if (users.isEmpty()) {
                    System.out.println("[DB-INFO] Connected to MySQL, but 'users' table is empty.");
                    System.out.println("          Run sql/schema.sql in MySQL or use 'Register New User' below.");
                } else {
                    System.out.println("[DB-INFO] Connected to MySQL. Loaded " + users.size() + " user(s).");
                }
            } catch (SQLException e) {
                System.out.println("[DB-WARN] MySQL error (" + e.getMessage() + "). Running in in-memory mode.");
                holidayService.setDao(null);
                notificationService.setDao(null);
                leaveService.setDao(null);
            }
        }
    }

    private void start() {
        System.out.println("==========================================================");
        System.out.println("       INTRANET LEAVE SCHEDULER (COMMAND LINE EDITION)    ");
        System.out.println("==========================================================");

        while (true) {
            System.out.println("\n--- FIRST PAGE: LOGIN / REGISTER / PUBLIC CALENDAR ---");
            System.out.println("1. Login to Leave Scheduler");
            System.out.println("2. Register New User");
            System.out.println("3. View Public Holiday Calendar");
            System.out.println("0. Exit Application");
            System.out.print("Select option: ");

            String choice = SCANNER.nextLine().trim();
            if ("0".equals(choice)) {
                System.out.println("Goodbye!");
                return;
            } else if ("3".equals(choice)) {
                holidayService.printHolidayCalendar();
            } else if ("2".equals(choice)) {
                handleRegisterUser();
            } else if ("1".equals(choice)) {
                User currentUser = handleLogin();
                if (currentUser != null) {
                    runUserSession(currentUser);
                }
            } else {
                System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void handleRegisterUser() {
        try {
            System.out.println("\n--- Register New User ---");
            System.out.print("Employee / Faculty ID (e.g., EMP05): ");
            String userId = SCANNER.nextLine().trim();
            System.out.print("Full Name: ");
            String name = SCANNER.nextLine().trim();
            System.out.print("Email ID: ");
            String email = SCANNER.nextLine().trim().toLowerCase();
            if (email.isEmpty() || leaveService.findUser(email) != null) {
                System.out.println("Registration failed: Email is empty or already exists.");
                return;
            }
            System.out.print("Password (min 4 chars): ");
            String password = SCANNER.nextLine().trim();
            if (password.length() < 4) {
                System.out.println("Registration failed: Password must be at least 4 characters.");
                return;
            }
            System.out.print("Department: ");
            String department = SCANNER.nextLine().trim();

            Role[] roles = Role.values();
            System.out.println("Select Role:");
            for (int i = 0; i < roles.length; i++) {
                System.out.printf("  %d) %s%n", i + 1, roles[i].getDisplayName());
            }
            System.out.print("Role number (1-" + roles.length + "): ");
            int roleIdx = Integer.parseInt(SCANNER.nextLine().trim()) - 1;
            if (roleIdx < 0 || roleIdx >= roles.length) {
                System.out.println("Registration failed: Invalid role number.");
                return;
            }

            System.out.print("Superior Email ID (leave blank if top-level): ");
            String superiorEmail = SCANNER.nextLine().trim();
            System.out.print("Join Date (YYYY-MM-DD, blank for today): ");
            String joinInput = SCANNER.nextLine().trim();
            LocalDate joinDate = joinInput.isEmpty() ? LocalDate.now() : LocalDate.parse(joinInput);

            User newUser = new User(
                    userId, name, email, password, department, roles[roleIdx], superiorEmail, joinDate);
            leaveService.registerUser(newUser);
            System.out.println("User registered successfully! You can now log in with " + email);
        } catch (DateTimeParseException e) {
            System.out.println("Registration failed: Invalid date format (use YYYY-MM-DD).");
        } catch (NumberFormatException e) {
            System.out.println("Registration failed: Enter a valid role number.");
        } catch (Exception e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private User handleLogin() {
        System.out.print("Email ID: ");
        String email = SCANNER.nextLine().trim();
        System.out.print("Password: ");
        String password = SCANNER.nextLine().trim();

        User user = leaveService.authenticate(email, password);
        if (user == null) {
            System.out.println("Login failed: Invalid email or password.");
            return null;
        }
        System.out.printf("%nWelcome, %s (%s | Dept: %s)%n",
                user.getName(), user.getRole().getDisplayName(), user.getDepartment());
        return user;
    }

    private void runUserSession(User user) {
        while (true) {
            int unread = notificationService.countUnreadFor(user.getEmail());
            int pendingQueue = leaveService.getPendingApprovalsForManager(user.getEmail()).size();

            System.out.println("\n================ MAIN MENU (" + user.getName() + ") ================");
            System.out.println("1. View Leave Eligibility & Full Leave History (since joining)");
            System.out.println("2. View Current Applications (Pending / Approved)");
            System.out.println("3. Apply for Leave");
            System.out.println("4. Withdraw Pending Leave Application");
            System.out.println("5. Cancel Approved Leave");
            System.out.println("6. Manager/Superior: Approve or Reject Leave (" + pendingQueue + " pending)");
            System.out.println("7. View Email / Notification Inbox (" + unread + " unread)");
            System.out.println("8. View Public Holiday Calendar");
            System.out.println("9. Run Periodic Leave Credit & Auto-Approval Sweep");
            System.out.println("10. Generate Leave Reports (Summary + Export CSV)");
            System.out.println("11. Change Password");
            System.out.println("0. Logout");
            System.out.print("Enter choice: ");

            String choice = SCANNER.nextLine().trim();
            switch (choice) {
                case "1":
                    showEligibilityAndHistory(user);
                    break;
                case "2":
                    showCurrentApplications(user);
                    break;
                case "3":
                    handleApplyLeave(user);
                    break;
                case "4":
                    handleWithdrawLeave(user);
                    break;
                case "5":
                    handleCancelLeave(user);
                    break;
                case "6":
                    handleManagerReview(user);
                    break;
                case "7":
                    notificationService.printInboxFor(user.getEmail());
                    break;
                case "8":
                    holidayService.printHolidayCalendar();
                    break;
                case "9":
                    handleAutomationSweep(user);
                    break;
                case "10":
                    handleReports();
                    break;
                case "11":
                    handleChangePassword(user);
                    break;
                case "0":
                    System.out.println("Logged out successfully.");
                    return;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    private void showEligibilityAndHistory(User user) {
        System.out.println("\n--- Leave Eligibility Details ---");
        System.out.println("Employee/Faculty : " + user.getName() + " (" + user.getUserId() + ")");
        System.out.println("Role / Dept      : " + user.getRole().getDisplayName() + " / " + user.getDepartment());
        System.out.println("Joined On        : " + user.getJoinDate());
        System.out.println("Superior Email   : " + (user.getSuperiorEmail().isEmpty() ? "N/A (Top Level)" : user.getSuperiorEmail()));
        for (LeaveType type : LeaveType.values()) {
            System.out.printf("  %-15s: %d day(s) available (Max %d, Periodic Credit +%d)%n",
                    type.getDisplayName(), user.getBalance(type),
                    type.getMaxBalanceDays(), type.getPeriodicCreditDays());
        }
        System.out.println("Total Eligible   : " + user.getTotalEligibleDays() + " day(s)");

        System.out.println("\n--- Full Leave History Since Joining ---");
        printApplicationsTable(leaveService.getUserApplications(user.getEmail()));
    }

    private void showCurrentApplications(User user) {
        System.out.println("\n--- Current Applications (For Approval / Cancellation) ---");
        printApplicationsTable(leaveService.getCurrentApplicationsForUser(user.getEmail()));
    }

    private void handleApplyLeave(User user) {
        try {
            System.out.println("\n--- Apply for Leave ---");
            System.out.println("Leave Types: 1) CASUAL  2) SICK  3) EARNED");
            System.out.print("Choose Leave Type (1-3): ");
            LeaveType type = parseLeaveType(SCANNER.nextLine().trim());

            System.out.print("From Date (YYYY-MM-DD): ");
            LocalDate fromDate = LocalDate.parse(SCANNER.nextLine().trim());
            System.out.print("To Date   (YYYY-MM-DD): ");
            LocalDate toDate = LocalDate.parse(SCANNER.nextLine().trim());

            System.out.print("Reason for Leave: ");
            String reason = SCANNER.nextLine().trim();
            System.out.print("Address for Communication while on Leave: ");
            String address = SCANNER.nextLine().trim();

            String defaultSup = user.getSuperiorEmail();
            System.out.print("Superior Email ID" + (defaultSup.isEmpty() ? ": " : " [" + defaultSup + "]: "));
            String supInput = SCANNER.nextLine().trim();
            String superiorEmail = supInput.isEmpty() ? defaultSup : supInput;

            LeaveApplication created = leaveService.applyForLeave(
                    user, type, fromDate, toDate, reason, address, superiorEmail);
            System.out.printf("Submitted %s for %d working day(s). Status: %s%n",
                    created.getApplicationId(), created.getWorkingDays(), created.getStatus().getLabel());
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format. Please use YYYY-MM-DD.");
        } catch (Exception e) {
            System.out.println("Could not apply for leave: " + e.getMessage());
        }
    }

    private void handleWithdrawLeave(User user) {
        showCurrentApplications(user);
        System.out.print("Enter Application ID to withdraw (e.g., LV-1001): ");
        String id = SCANNER.nextLine().trim();
        try {
            leaveService.withdrawLeave(user, id);
            System.out.println("Leave application " + id + " withdrawn.");
        } catch (Exception e) {
            System.out.println("Withdraw failed: " + e.getMessage());
        }
    }

    private void handleCancelLeave(User user) {
        showCurrentApplications(user);
        System.out.print("Enter Approved Application ID to cancel: ");
        String id = SCANNER.nextLine().trim();
        try {
            leaveService.cancelApprovedLeave(user, id);
            System.out.println("Approved leave " + id + " cancelled and balance restored.");
        } catch (Exception e) {
            System.out.println("Cancellation failed: " + e.getMessage());
        }
    }

    private void handleManagerReview(User manager) {
        if (!manager.getRole().canApprove()) {
            System.out.println("Only Managers/HODs/Superiors can approve or reject applications.");
            return;
        }
        List<LeaveApplication> pending = leaveService.getPendingApprovalsForManager(manager.getEmail());
        if (pending.isEmpty()) {
            System.out.println("No pending leave applications assigned to you.");
            return;
        }
        System.out.println("\n--- Pending Leave Applications for Your Approval ---");
        printApplicationsTable(pending);

        System.out.print("Enter Application ID to review: ");
        String id = SCANNER.nextLine().trim();
        System.out.print("Action (A = Approve, R = Reject): ");
        String act = SCANNER.nextLine().trim().toUpperCase();
        if (!"A".equals(act) && !"R".equals(act)) {
            System.out.println("Cancelled review: invalid action.");
            return;
        }
        System.out.print("Comment (optional): ");
        String comment = SCANNER.nextLine().trim();

        try {
            leaveService.reviewApplication(manager, id, "A".equals(act), comment);
            System.out.println("Application " + id + " updated.");
        } catch (Exception e) {
            System.out.println("Review failed: " + e.getMessage());
        }
    }

    private void handleAutomationSweep(User user) {
        if (!user.getRole().canApprove()) {
            System.out.println("Only Managers/HODs/Admins can trigger periodic leave crediting.");
            return;
        }
        int autoApproved = leaveService.runAutoApprovalSweep();
        System.out.println("Auto-Approval Sweep completed: " + autoApproved + " overdue request(s) auto-approved.");

        System.out.print("Run Periodic Leave Credit for all users? (Y/N): ");
        if ("Y".equalsIgnoreCase(SCANNER.nextLine().trim())) {
            System.out.print("Enter Period Label (e.g., Q1-2027): ");
            String period = SCANNER.nextLine().trim();
            if (period.isEmpty()) {
                period = "Current-Cycle";
            }
            int credited = leaveService.runPeriodicLeaveCredit(period);
            System.out.println("Periodic leave credited and notifications sent to " + credited + " user(s).");
        }
    }

    private void handleReports() {
        reportService.printSummaryReport();
        System.out.print("Export CSV report to reports/leave_report.csv? (Y/N): ");
        if ("Y".equalsIgnoreCase(SCANNER.nextLine().trim())) {
            try {
                String path = reportService.exportCsvReport("reports/leave_report.csv");
                System.out.println("Report exported to: " + path);
            } catch (IOException e) {
                System.out.println("Failed to export CSV: " + e.getMessage());
            }
        }
    }

    private void handleChangePassword(User user) {
        System.out.print("Enter current password: ");
        String current = SCANNER.nextLine().trim();
        if (!user.verifyPassword(current)) {
            System.out.println("Current password is incorrect.");
            return;
        }
        System.out.print("Enter new password (min 4 chars): ");
        String next = SCANNER.nextLine().trim();
        try {
            leaveService.changePassword(user, next);
            System.out.println("Password changed successfully.");
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private LeaveType parseLeaveType(String input) {
        switch (input) {
            case "1":
                return LeaveType.CASUAL;
            case "2":
                return LeaveType.SICK;
            case "3":
                return LeaveType.EARNED;
            default:
                throw new IllegalArgumentException("Choose 1 (CASUAL), 2 (SICK), or 3 (EARNED).");
        }
    }

    private void printApplicationsTable(List<LeaveApplication> list) {
        if (list.isEmpty()) {
            System.out.println("  No leave records found.");
            return;
        }
        System.out.printf("%-8s | %-20s | %-12s | %-10s | %-10s | %-4s | %-16s | %s%n",
                "ID", "Applicant", "Type", "From", "To", "Days", "Status", "Reason");
        System.out.println("------------------------------------------------------------------------------------------------------");
        for (LeaveApplication app : list) {
            System.out.printf("%-8s | %-20s | %-12s | %-10s | %-10s | %-4d | %-16s | %s%n",
                    app.getApplicationId(),
                    app.getApplicantEmail(),
                    app.getLeaveType().name(),
                    app.getFromDate(),
                    app.getToDate(),
                    app.getWorkingDays(),
                    app.getStatus().getLabel(),
                    app.getReason());
        }
    }
}
