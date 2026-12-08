package com.leavescheduler.model;

import java.time.LocalDate;

/**
 * Represents an official organization/college public holiday.
 */
public class Holiday {
    private final LocalDate date;
    private final String name;
    private final String category;

    public Holiday(LocalDate date, String name, String category) {
        this.date = date;
        this.name = name;
        this.category = category;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }
}
