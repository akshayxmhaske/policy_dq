package com.policydq.models;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Severity levels for validation findings, ordered from least to most severe.
 */
public enum Severity {
    INFO("info", 0),
    WARNING("warning", 1),
    ERROR("error", 2),
    CRITICAL("critical", 3);

    private final String label;
    private final int level;

    Severity(String label, int level) {
        this.label = label;
        this.level = level;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    public int getLevel() {
        return level;
    }

    /**
     * Returns true if this severity is at or above the given threshold.
     */
    public boolean meetsThreshold(Severity threshold) {
        return this.level >= threshold.level;
    }

    /**
     * Parse a severity from its string label (case-insensitive).
     */
    public static Severity fromString(String value) {
        if (value == null || value.isBlank()) {
            return ERROR; // default
        }
        for (Severity s : values()) {
            if (s.label.equalsIgnoreCase(value.trim()) || s.name().equalsIgnoreCase(value.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown severity: " + value
                + ". Valid values: info, warning, error, critical");
    }
}
