package com.leavescheduler.service;

import com.leavescheduler.dao.LeaveSchedulerDao;
import com.leavescheduler.model.Holiday;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages the organization/college public holiday calendar and working-day calculation.
 */
public class HolidayService {
    private final List<Holiday> holidays = new ArrayList<>();
    private final Set<LocalDate> holidayDates = new HashSet<>();
    private LeaveSchedulerDao dao;

    public void setDao(LeaveSchedulerDao dao) {
        this.dao = dao;
    }

    public void loadExisting(List<Holiday> existing) {
        holidays.clear();
        holidayDates.clear();
        for (Holiday h : existing) {
            if (holidayDates.add(h.getDate())) {
                holidays.add(h);
            }
        }
        holidays.sort(Comparator.comparing(Holiday::getDate));
    }

    public void addHoliday(LocalDate date, String name, String category) {
        if (holidayDates.add(date)) {
            Holiday holiday = new Holiday(date, name, category);
            holidays.add(holiday);
            holidays.sort(Comparator.comparing(Holiday::getDate));
            if (dao != null) {
                try {
                    dao.insertHoliday(holiday);
                } catch (SQLException e) {
                    System.out.println("[DB-WARN] Could not save holiday: " + e.getMessage());
                }
            }
        }
    }

    public boolean isPublicHoliday(LocalDate date) {
        return holidayDates.contains(date);
    }

    public int calculateWorkingDays(LocalDate fromDate, LocalDate toDate) {
        int workingDays = 0;
        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            DayOfWeek dow = cursor.getDayOfWeek();
            boolean weekend = (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY);
            if (!weekend && !isPublicHoliday(cursor)) {
                workingDays++;
            }
            cursor = cursor.plusDays(1);
        }
        return workingDays;
    }

    public List<Holiday> getAllHolidays() {
        return Collections.unmodifiableList(holidays);
    }

    public void printHolidayCalendar() {
        System.out.println("\n=======================================================");
        System.out.println("       PUBLIC HOLIDAY CALENDAR (ORG / COLLEGE)         ");
        System.out.println("=======================================================");
        System.out.printf("%-12s | %-30s | %-10s%n", "Date", "Holiday Name", "Type");
        System.out.println("-------------------------------------------------------");
        for (Holiday h : holidays) {
            System.out.printf("%-12s | %-30s | %-10s%n",
                    h.getDate(), h.getName(), h.getCategory());
        }
        System.out.println("=======================================================");
    }
}
