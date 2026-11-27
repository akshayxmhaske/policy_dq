package com.policydq.validators;

import com.policydq.models.*;

import java.util.*;

/**
 * Validates that a field has unique values across all records in the dataset.
 * This validator requires the full dataset to perform its check.
 */
public class UniquenessValidator implements FieldValidator {

    @Override
    public List<ValidationFinding> validate(DataRecord record, Rule rule) {
        // Single-record validation is not meaningful for uniqueness.
        // The real check happens in validateDataSet.
        return Collections.emptyList();
    }

    @Override
    public List<ValidationFinding> validateDataSet(DataSet dataSet, Rule rule) {
        String fieldName = rule.field();

        // Track seen values and their first occurrence index
        Map<String, Integer> seen = new LinkedHashMap<>();
        List<ValidationFinding> findings = new ArrayList<>();

        for (DataRecord record : dataSet.getRecords()) {
            String value = record.getValue(fieldName);

            // Skip null/empty values for uniqueness checks
            if (value == null || value.isBlank()) {
                continue;
            }

            String normalizedValue = value.trim();
            Integer firstIndex = seen.get(normalizedValue);

            if (firstIndex != null) {
                findings.add(new ValidationFinding(
                        rule.id(),
                        fieldName,
                        record.getIndex(),
                        rule.severity(),
                        String.format(
                                "Field '%s' value '%s' is not unique (first seen at record %d)",
                                fieldName, normalizedValue, firstIndex),
                        normalizedValue
                ));
            } else {
                seen.put(normalizedValue, record.getIndex());
            }
        }

        return findings;
    }

    @Override
    public boolean requiresFullDataSet() {
        return true;
    }
}
