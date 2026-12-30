package com.variance.model;

import java.util.Objects;

/**
 * An item category whose daily variance can be recorded.
 */
public class ItemType {

    private String id;
    private String name;
    private boolean active = true;

    public ItemType() {
    }

    public ItemType(String id, String name, boolean active) {
        this.id = Objects.requireNonNull(id, "id");
        setName(name);
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Item name must not be blank");
        }
        this.name = name.trim();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name;
    }
}
