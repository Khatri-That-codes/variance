package com.variance.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test suite for CalendarService.
 */
class CalendarServiceTest {

    private CalendarService calendarService;

    @BeforeEach
    void setUp() {
        calendarService = new CalendarService();
    }

    @Test
    void testGetWorkingDatesExcludeWeekends() {
        YearMonth december2026 = YearMonth.of(2026, 12);
        List<LocalDate> workingDates = calendarService.getWorkingDates(december2026, false);
        // Verify exclusion of weekends
        assertFalse(workingDates.contains(LocalDate.of(2026, 12, 5))); // Saturday
        assertFalse(workingDates.contains(LocalDate.of(2026, 12, 6))); // Sunday
        assertTrue(workingDates.size() > 0);
    }

    @Test
    void testGetWorkingDatesIncludeWeekends() {
        YearMonth december2026 = YearMonth.of(2026, 12);
        List<LocalDate> workingDates = calendarService.getWorkingDates(december2026, true);
        // Verify inclusion of weekends
        assertTrue(workingDates.contains(LocalDate.of(2026, 12, 5))); // Saturday
        assertTrue(workingDates.contains(LocalDate.of(2026, 12, 6))); // Sunday
    }

    @Test
    void testGetNextWorkingDayWithWeekends() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        LocalDate nextDay = calendarService.getNextWorkingDay(friday, true);
        assertEquals(LocalDate.of(2026, 12, 5), nextDay); // Saturday

        LocalDate sunday = LocalDate.of(2026, 12, 6);
        nextDay = calendarService.getNextWorkingDay(sunday, true);
        assertEquals(LocalDate.of(2026, 12, 7), nextDay); // Monday
    }

    @Test
    void testGetNextWorkingDayExcludeWeekends() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        LocalDate nextDay = calendarService.getNextWorkingDay(friday, false);
        assertEquals(LocalDate.of(2026, 12, 7), nextDay); // Skips to Monday
    }

    @Test
    void testGetPreviousWorkingDayWithWeekends() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        LocalDate previousDay = calendarService.getPreviousWorkingDay(monday, true);
        assertEquals(LocalDate.of(2026, 12, 6), previousDay); // Sunday
    }

    @Test
    void testGetPreviousWorkingDayExcludeWeekends() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        LocalDate previousDay = calendarService.getPreviousWorkingDay(monday, false);
        assertEquals(LocalDate.of(2026, 12, 4), previousDay); // Skips to Friday
    }
}