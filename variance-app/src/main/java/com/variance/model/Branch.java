package com.variance.model;

import java.util.Objects;

/**
 * A factory branch tracked by the application.
 */
public class Branch {

    private String id;
    private String name;

    public Branch() {
    }

    public Branch(String id, String name) {
        this.id = Objects.requireNonNull(id, "id");
        setName(name);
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
            throw new IllegalArgumentException("Branch name must not be blank");
        }
        this.name = name.trim();
    }

    @Override
    public String toString() {
        return name;
    }
}
