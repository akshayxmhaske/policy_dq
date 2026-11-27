package com.policydq.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a single validation finding (violation).
 *
 * @param ruleId     The ID of the rule that was violated.
 * @param field      The field name involved (may be null for cross-field rules).
 * @param recordIndex The 0-based index of the record in the dataset.
 * @param severity   The severity of the violation.
 * @param message    A human-readable description of the violation.
 * @param actualValue The actual value that caused the violation (may be null).
 */
public record ValidationFinding(
        @JsonProperty("rule_id") String ruleId,
        @JsonProperty("field") String field,
        @JsonProperty("record_index") int recordIndex,
        @JsonProperty("severity") Severity severity,
        @JsonProperty("message") String message,
        @JsonProperty("actual_value") String actualValue
) implements Comparable<ValidationFinding> {

    /**
     * Natural ordering: by severity (descending), then record index, then rule ID, then field.
     * This ensures deterministic ordering of findings in reports.
     */
    @Override
    public int compareTo(ValidationFinding other) {
        // Higher severity first
        int cmp = Integer.compare(other.severity.getLevel(), this.severity.getLevel());
        if (cmp != 0) return cmp;

        // Then by record index
        cmp = Integer.compare(this.recordIndex, other.recordIndex);
        if (cmp != 0) return cmp;

        // Then by rule ID
        cmp = this.ruleId.compareTo(other.ruleId);
        if (cmp != 0) return cmp;

        // Then by field (null-safe)
        String f1 = this.field != null ? this.field : "";
        String f2 = other.field != null ? other.field : "";
        return f1.compareTo(f2);
    }
}
