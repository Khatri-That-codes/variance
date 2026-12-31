package com.variance.service;

import com.variance.model.VarianceRecord;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A service for managing variance records and calculating totals.
 */
public class VarianceService {

    private final List<VarianceRecord> records;

    public VarianceService() {
        this.records = new ArrayList<>();
    }

    public VarianceService(List<VarianceRecord> records) {
        this.records = Objects.requireNonNull(records, "records");
    }

    /**
     * Sets or updates an entry for a specific branch, item, and date.
     *
     * @param branchId The branch ID.
     * @param itemId The item ID.
     * @param date The date of the entry.
     * @param amount The numerical amount (positive or negative).
     */
    public void setEntry(String branchId, String itemId, LocalDate date, BigDecimal amount) {
        Objects.requireNonNull(branchId, "branchId");
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(amount, "amount");
        records.removeIf(record -> record.getBranchId().equals(branchId)
                && record.getItemId().equals(itemId)
                && record.getDate().equals(date));
        records.add(new VarianceRecord(branchId, itemId, date, amount));
    }

    public void removeEntriesForBranch(String branchId) {
        records.removeIf(record -> record.getBranchId().equals(branchId));
    }

    public void removeEntriesForItem(String itemId) {
        records.removeIf(record -> record.getItemId().equals(itemId));
    }

    public void clearEntries() {
        records.clear();
    }

    public List<VarianceRecord> getRecords() {
        return List.copyOf(records);
    }

    /**
     * Gets the variance entry for a specific branch, item, and date.
     *
     * @param branchId The branch ID.
     * @param itemId The item ID.
     * @param date The date of the entry.
     * @return The amount, or BigDecimal.ZERO if not found.
     */
    public BigDecimal getEntry(String branchId, String itemId, LocalDate date) {
        return records.stream()
                .filter(record -> record.getBranchId().equals(branchId)
                        && record.getItemId().equals(itemId)
                        && record.getDate().equals(date))
                .map(VarianceRecord::getAmount)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    /**
     * Calculates the daily total for a branch.
     *
     * @param branchId The branch ID.
     * @param date The day for the total.
     * @return The branch-wide total variance for the day.
     */
    public BigDecimal getDailyTotal(String branchId, LocalDate date) {
        return records.stream()
                .filter(record -> record.getBranchId().equals(branchId)
                        && record.getDate().equals(date))
                .map(VarianceRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates the item monthly total for a branch.
     *
     * @param branchId The branch ID.
     * @param itemId The item ID.
     * @param month The year-month for the total.
     * @return The total variance for the item in the month.
     */
    public BigDecimal getItemMonthlyTotal(String branchId, String itemId, YearMonth month) {
        return records.stream()
                .filter(record -> record.getBranchId().equals(branchId)
                        && record.getItemId().equals(itemId)
                        && isWithinMonth(record.getDate(), month))
                .map(VarianceRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates the monthly total for a branch across all items.
     *
     * @param branchId The branch ID.
     * @param month The year-month for the total.
     * @return The total variance for the branch in the month.
     */
    public BigDecimal getBranchMonthlyTotal(String branchId, YearMonth month) {
        return records.stream()
                .filter(record -> record.getBranchId().equals(branchId)
                        && isWithinMonth(record.getDate(), month))
                .map(VarianceRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Helper method to check if a date lies within a YearMonth.
     */
    private boolean isWithinMonth(LocalDate date, YearMonth month) {
        return YearMonth.from(date).equals(month);
    }
}