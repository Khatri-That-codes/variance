package com.variance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a single variance record for a specific branch/item/date.
 */
public class VarianceRecord {

    private String branchId;
    private String itemId;
    private LocalDate date;
    private BigDecimal amount;

    public VarianceRecord() {
    }

    public VarianceRecord(String branchId, String itemId, LocalDate date, BigDecimal amount) {
        setBranchId(branchId);
        setItemId(itemId);
        setDate(date);
        setAmount(amount);
    }

    public String getBranchId() {
        return branchId;
    }

    public void setBranchId(String branchId) {
        this.branchId = java.util.Objects.requireNonNull(branchId, "branchId");
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = java.util.Objects.requireNonNull(itemId, "itemId");
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = java.util.Objects.requireNonNull(date, "date");
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = java.util.Objects.requireNonNull(amount, "amount");
    }
}