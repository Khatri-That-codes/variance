package com.variance.service;

import com.variance.model.VarianceRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test suite for VarianceService.
 */
class VarianceServiceTest {

    private VarianceService varianceService;

    @BeforeEach
    void setUp() {
        varianceService = new VarianceService();
    }

    @Test
    void testSetAndGetEntry() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        varianceService.setEntry("branch1", "item1", date, BigDecimal.valueOf(100.50));

        BigDecimal value = varianceService.getEntry("branch1", "item1", date);
        assertEquals(BigDecimal.valueOf(100.50), value);
    }

    @Test
    void testGetEntryWhenUnset() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        BigDecimal value = varianceService.getEntry("branch1", "item1", date);
        assertEquals(BigDecimal.ZERO, value);
    }

    @Test
    void testGetDailyTotal() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        varianceService.setEntry("branch1", "item1", date, BigDecimal.valueOf(100.50));
        varianceService.setEntry("branch1", "item2", date, BigDecimal.valueOf(-50.25));

        BigDecimal total = varianceService.getDailyTotal("branch1", date);
        assertEquals(BigDecimal.valueOf(50.25), total);
    }

    @Test
    void testGetItemMonthlyTotal() {
        YearMonth december = YearMonth.of(2026, 12);
        varianceService.setEntry("branch1", "item1", LocalDate.of(2026, 12, 1), BigDecimal.valueOf(100.50));
        varianceService.setEntry("branch1", "item1", LocalDate.of(2026, 12, 2), BigDecimal.valueOf(50.25));

        BigDecimal total = varianceService.getItemMonthlyTotal("branch1", "item1", december);
        assertEquals(BigDecimal.valueOf(150.75), total);
    }

    @Test
    void testGetBranchMonthlyTotal() {
        YearMonth december = YearMonth.of(2026, 12);
        varianceService.setEntry("branch1", "item1", LocalDate.of(2026, 12, 1), BigDecimal.valueOf(100.50));
        varianceService.setEntry("branch1", "item2", LocalDate.of(2026, 12, 2), BigDecimal.valueOf(-50.25));

        BigDecimal total = varianceService.getBranchMonthlyTotal("branch1", december);
        assertEquals(BigDecimal.valueOf(50.25), total);
    }
}