package com.leavescheduler.data;

import com.leavescheduler.model.LeaveApplication;
import com.leavescheduler.model.LeaveStatus;
import com.leavescheduler.model.LeaveType;
import com.leavescheduler.model.Role;
import com.leavescheduler.model.User;
import com.leavescheduler.service.HolidayService;
import com.leavescheduler.service.LeaveService;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Seeds sample Organization & College users, public holidays, and historical leave records.
 */
public final class SeedData {
    private SeedData() {}

    public static void initialize(HolidayService holidayService, LeaveService leaveService) {
        // 1. Public Holiday Calendar
        holidayService.addHoliday(LocalDate.of(2026, 1, 1), "New Year's Day", "General");
        holidayService.addHoliday(LocalDate.of(2026, 1, 26), "Republic Day", "National");
        holidayService.addHoliday(LocalDate.of(2026, 5, 1), "May Day / Labour Day", "National");
        holidayService.addHoliday(LocalDate.of(2026, 8, 15), "Independence Day", "National");
        holidayService.addHoliday(LocalDate.of(2026, 10, 2), "Gandhi Jayanti", "National");
        holidayService.addHoliday(LocalDate.of(2026, 11, 1), "Karnataka Rajyotsava", "Regional");
        holidayService.addHoliday(LocalDate.of(2026, 12, 25), "Christmas Day", "General");

        // 2. Corporate Hierarchy: Engineer -> Manager -> Business Manager -> Managing Director
        User md = new User("EMP01", "Arjun Mehta", "md@org.com", "pass123",
                "Executive", Role.MANAGING_DIRECTOR, "", LocalDate.of(2020, 4, 1));
        User bm = new User("EMP02", "Priya Nair", "bm@org.com", "pass123",
                "Engineering", Role.BUSINESS_MANAGER, "md@org.com", LocalDate.of(2021, 6, 15));
        User mgr = new User("EMP03", "Rohan Kulkarni", "manager@org.com", "pass123",
                "Engineering", Role.MANAGER, "bm@org.com", LocalDate.of(2022, 2, 10));
        User eng = new User("EMP04", "Ananya Sharma", "engineer@org.com", "pass123",
                "Engineering", Role.ENGINEER, "manager@org.com", LocalDate.of(2024, 7, 1));

        // 3. College Hierarchy: Lecturer -> Professor -> HOD -> Principal
        User principal = new User("FAC01", "Dr. Kavita Rao", "principal@college.edu", "pass123",
                "Administration", Role.PRINCIPAL, "", LocalDate.of(2019, 8, 1));
        User hod = new User("FAC02", "Dr. Suresh Iyer", "hod@college.edu", "pass123",
                "Computer Applications", Role.HOD, "principal@college.edu", LocalDate.of(2021, 1, 5));
        User prof = new User("FAC03", "Prof. Neha Verma", "professor@college.edu", "pass123",
                "Computer Applications", Role.PROFESSOR, "hod@college.edu", LocalDate.of(2022, 9, 12));
        User lect = new User("FAC04", "Vikram Das", "lecturer@college.edu", "pass123",
                "Computer Applications", Role.LECTURER, "hod@college.edu", LocalDate.of(2025, 1, 20));

        leaveService.registerUser(md);
        leaveService.registerUser(bm);
        leaveService.registerUser(mgr);
        leaveService.registerUser(eng);
        leaveService.registerUser(principal);
        leaveService.registerUser(hod);
        leaveService.registerUser(prof);
        leaveService.registerUser(lect);

        // 4. Historical Leave Record (since joining) for Engineer
        LeaveApplication pastEng = new LeaveApplication(
                "LV-0901",
                "engineer@org.com",
                "manager@org.com",
                LeaveType.CASUAL,
                LocalDate.of(2025, 3, 10),
                LocalDate.of(2025, 3, 11),
                2,
                "Family function",
                "Bengaluru, +91-9876543210",
                LocalDateTime.of(2025, 3, 5, 10, 0));
        pastEng.updateStatus(LeaveStatus.APPROVED, "Approved - enjoy!", LocalDateTime.of(2025, 3, 6, 9, 30));
        leaveService.addHistoricalApplication(pastEng);

        // 5. Pending Leave (> 48h old) to demonstrate Auto-Approval & Manager Review
        LeaveApplication pendingEng = new LeaveApplication(
                "LV-0999",
                "engineer@org.com",
                "manager@org.com",
                LeaveType.SICK,
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 14),
                1,
                "Dental appointment",
                "Indiranagar, Bengaluru",
                LocalDateTime.now().minusHours(72));
        leaveService.addHistoricalApplication(pendingEng);
    }
}
