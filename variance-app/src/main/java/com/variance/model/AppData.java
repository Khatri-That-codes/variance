package com.variance.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Root persisted state for branches, item types, and variance entries.
 */
public class AppData {

    private List<Branch> branches = new ArrayList<>();
    private List<ItemType> itemTypes = new ArrayList<>();
    private List<VarianceRecord> entries = new ArrayList<>();

    public List<Branch> getBranches() {
        return branches;
    }

    public void setBranches(List<Branch> branches) {
        this.branches = branches == null ? new ArrayList<>() : new ArrayList<>(branches);
    }

    public List<ItemType> getItemTypes() {
        return itemTypes;
    }

    public void setItemTypes(List<ItemType> itemTypes) {
        this.itemTypes = itemTypes == null ? new ArrayList<>() : new ArrayList<>(itemTypes);
    }

    public List<VarianceRecord> getEntries() {
        return entries;
    }

    public void setEntries(List<VarianceRecord> entries) {
        this.entries = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
    }
}
