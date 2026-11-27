package com.policydq.validators;

import com.policydq.models.*;

import java.util.Collections;
import java.util.List;

/**
 * Validates that a field value matches an expected data type.
 * Supported types: string, integer, decimal, boolean, date.
 */
public class TypeCheckValidator implements FieldValidator {

    @Override
    public List<ValidationFinding> validate(DataRecord record, Rule rule) {
        String fieldName = rule.field();
        String value = record.getValue(fieldName);

        // Skip null/empty — that's the job of RequiredFieldValidator
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }

        String expectedType = rule.getRequiredStringParam("expected_type").toLowerCase();

        boolean valid = switch (expectedType) {
            case "string" -> true; // All values are strings
            case "integer", "int" -> isInteger(value);
            case "decimal", "float", "double", "number" -> isDecimal(value);
            case "boolean", "bool" -> isBoolean(value);
            case "date" -> isDate(value);
            default -> throw new IllegalArgumentException(
                    "Unknown type for type_check: " + expectedType);
        };

        if (!valid) {
            return List.of(new ValidationFinding(
                    rule.id(),
                    fieldName,
                    record.getIndex(),
                    rule.severity(),
                    String.format("Field '%s' value '%s' is not a valid %s",
                            fieldName, value, expectedType),
                    value
            ));
        }

        return Collections.emptyList();
    }

    private boolean isInteger(String value) {
        try {
            Long.parseLong(value.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean isDecimal(String value) {
        try {
            Double.parseDouble(value.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean isBoolean(String value) {
        String v = value.trim().toLowerCase();
        return v.equals("true") || v.equals("false")
                || v.equals("1") || v.equals("0")
                || v.equals("yes") || v.equals("no");
    }

    private boolean isDate(String value) {
        // Accept ISO-8601 date formats: yyyy-MM-dd, yyyy/MM/dd
        return value.trim().matches(
                "\\d{4}[-/]\\d{2}[-/]\\d{2}(T\\d{2}:\\d{2}(:\\d{2})?)?");
    }
}
