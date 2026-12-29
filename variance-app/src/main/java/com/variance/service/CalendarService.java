package com.variance.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * A service for generating working dates and handling date navigation.
 */
public class CalendarService {

    /**
     * Returns all working dates in a specific year/month, optionally including weekends.
     *
     * @param month The year-month to generate dates for.
     * @param includeWeekends Whether weekends are part of the working calendar.
     * @return A list of working dates.
     */
    public List<LocalDate> getWorkingDates(YearMonth month, boolean includeWeekends) {
        List<LocalDate> workingDates = new ArrayList<>();
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate currentDate = month.atDay(day);
            if (includeWeekends || !(currentDate.getDayOfWeek() == DayOfWeek.SATURDAY || currentDate.getDayOfWeek() == DayOfWeek.SUNDAY)) {
                workingDates.add(currentDate);
            }
        }
        return workingDates;
    }

    /**
     * Finds the next working day after the given date.
     *
     * @param current The current date.
     * @param includeWeekends Whether weekends are part of the working calendar.
     * @return The next working day.
     */
    public LocalDate getNextWorkingDay(LocalDate current, boolean includeWeekends) {
        LocalDate nextDay = current.plusDays(1);
        while (!includeWeekends && (nextDay.getDayOfWeek() == DayOfWeek.SATURDAY || nextDay.getDayOfWeek() == DayOfWeek.SUNDAY)) {
            nextDay = nextDay.plusDays(1);
        }
        return nextDay;
    }

    /**
     * Finds the previous working day before the given date.
     *
     * @param current The current date.
     * @param includeWeekends Whether weekends are part of the working calendar.
     * @return The previous working day.
     */
    public LocalDate getPreviousWorkingDay(LocalDate current, boolean includeWeekends) {
        LocalDate previousDay = current.minusDays(1);
        while (!includeWeekends && (previousDay.getDayOfWeek() == DayOfWeek.SATURDAY || previousDay.getDayOfWeek() == DayOfWeek.SUNDAY)) {
            previousDay = previousDay.minusDays(1);
        }
        return previousDay;
    }
}