package com.policydq.models;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Enumeration of supported validation rule types.
 */
public enum RuleType {
    REQUIRED("required"),
    TYPE_CHECK("type_check"),
    REGEX("regex"),
    RANGE("range"),
    UNIQUENESS("uniqueness"),
    CROSS_FIELD("cross_field");

    private final String label;

    RuleType(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    /**
     * Parse a rule type from its string label (case-insensitive).
     */
    public static RuleType fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Rule type cannot be null or blank");
        }
        for (RuleType rt : values()) {
            if (rt.label.equalsIgnoreCase(value.trim()) || rt.name().equalsIgnoreCase(value.trim())) {
                return rt;
            }
        }
        throw new IllegalArgumentException("Unknown rule type: " + value);
    }
}
