package com.variance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a single variance record for a specific branch/item/date.
 */
public class VarianceRecord {

    private final String branchId;
    private final String itemId;
    private final LocalDate date;
    private final BigDecimal amount;

    public VarianceRecord(String branchId, String itemId, LocalDate date, BigDecimal amount) {
        this.branchId = branchId;
        this.itemId = itemId;
        this.date = date;
        this.amount = amount;
    }

    public String getBranchId() {
        return branchId;
    }

    public String getItemId() {
        return itemId;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}