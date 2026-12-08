package com.leavescheduler.service;

import com.leavescheduler.model.LeaveApplication;
import com.leavescheduler.model.LeaveStatus;
import com.leavescheduler.model.LeaveType;
import com.leavescheduler.model.User;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates organization/department leave summary reports in CLI and CSV format.
 */
public class ReportService {
    private final LeaveService leaveService;

    public ReportService(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    public void printSummaryReport() {
        Map<LeaveStatus, Integer> statusCounts = new EnumMap<>(LeaveStatus.class);
        for (LeaveStatus st : LeaveStatus.values()) {
            statusCounts.put(st, 0);
        }
        Map<String, Integer> deptDays = new LinkedHashMap<>();

        for (LeaveApplication app : leaveService.getAllApplications()) {
            statusCounts.put(app.getStatus(), statusCounts.get(app.getStatus()) + 1);
            User u = leaveService.findUser(app.getApplicantEmail());
            if (u != null && app.getStatus().isApproved()) {
                deptDays.put(u.getDepartment(),
                        deptDays.getOrDefault(u.getDepartment(), 0) + app.getWorkingDays());
            }
        }

        System.out.println("\n================ LEAVE SCHEDULER REPORT ================");
        System.out.println("Application Status Breakdown:");
        for (Map.Entry<LeaveStatus, Integer> e : statusCounts.entrySet()) {
            System.out.printf("  %-18s : %d%n", e.getKey().getLabel(), e.getValue());
        }

        System.out.println("\nApproved Leave Days by Department:");
        if (deptDays.isEmpty()) {
            System.out.println("  No approved leaves recorded yet.");
        } else {
            for (Map.Entry<String, Integer> e : deptDays.entrySet()) {
                System.out.printf("  %-18s : %d day(s)%n", e.getKey(), e.getValue());
            }
        }

        System.out.println("\nEmployee / Faculty Current Leave Balances:");
        System.out.printf("%-20s | %-18s | %-6s | %-6s | %-6s%n",
                "Name", "Role", "Casual", "Sick", "Earned");
        System.out.println("-------------------------------------------------------------------");
        for (User u : leaveService.getAllUsers()) {
            System.out.printf("%-20s | %-18s | %-6d | %-6d | %-6d%n",
                    u.getName(),
                    u.getRole().getDisplayName(),
                    u.getBalance(LeaveType.CASUAL),
                    u.getBalance(LeaveType.SICK),
                    u.getBalance(LeaveType.EARNED));
        }
        System.out.println("=========================================================");
    }

    public String exportCsvReport(String filePath) throws IOException {
        File file = new File(filePath);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.println("ApplicationID,ApplicantEmail,SuperiorEmail,LeaveType,FromDate,ToDate,WorkingDays,Status,Reason");
            for (LeaveApplication app : leaveService.getAllApplications()) {
                out.printf("%s,%s,%s,%s,%s,%s,%d,%s,\"%s\"%n",
                        app.getApplicationId(),
                        app.getApplicantEmail(),
                        app.getSuperiorEmail(),
                        app.getLeaveType().name(),
                        app.getFromDate(),
                        app.getToDate(),
                        app.getWorkingDays(),
                        app.getStatus().name(),
                        app.getReason().replace("\"", "'"));
            }
        }
        return file.getAbsolutePath();
    }
}
