package com.policydq.validators;

import com.policydq.models.DataRecord;
import com.policydq.models.DataSet;
import com.policydq.models.Rule;
import com.policydq.models.ValidationFinding;

import java.util.List;

/**
 * Interface for field-level validators.
 * Each implementation handles one RuleType.
 */
public interface FieldValidator {

    /**
     * Validate a single record against a rule.
     *
     * @param record The data record to validate.
     * @param rule   The rule to apply.
     * @return A list of findings (empty if the record passes).
     */
    List<ValidationFinding> validate(DataRecord record, Rule rule);

    /**
     * Validate the entire dataset against a rule (for rules like uniqueness
     * that need to see all records). Default implementation delegates to
     * per-record validation.
     *
     * @param dataSet The full dataset.
     * @param rule    The rule to apply.
     * @return A list of findings.
     */
    default List<ValidationFinding> validateDataSet(DataSet dataSet, Rule rule) {
        return dataSet.getRecords().stream()
                .flatMap(record -> validate(record, rule).stream())
                .toList();
    }

    /**
     * Whether this validator needs to see the full dataset (e.g., uniqueness checks).
     */
    default boolean requiresFullDataSet() {
        return false;
    }
}
