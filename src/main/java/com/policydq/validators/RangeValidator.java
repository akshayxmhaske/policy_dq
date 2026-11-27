package com.policydq.validators;

import com.policydq.models.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Validates that a numeric field value falls within a specified min/max range.
 * Supports both integer and decimal ranges.
 */
public class RangeValidator implements FieldValidator {

    @Override
    public List<ValidationFinding> validate(DataRecord record, Rule rule) {
        String fieldName = rule.field();
        String value = record.getValue(fieldName);

        // Skip null/empty
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }

        double numValue;
        try {
            numValue = Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return List.of(new ValidationFinding(
                    rule.id(),
                    fieldName,
                    record.getIndex(),
                    rule.severity(),
                    String.format("Field '%s' value '%s' is not numeric; cannot check range",
                            fieldName, value),
                    value
            ));
        }

        List<ValidationFinding> findings = new ArrayList<>();

        Object minObj = rule.params().get("min");
        if (minObj != null) {
            double min = toDouble(minObj);
            if (numValue < min) {
                findings.add(new ValidationFinding(
                        rule.id(),
                        fieldName,
                        record.getIndex(),
                        rule.severity(),
                        String.format("Field '%s' value %s is below minimum %s",
                                fieldName, value, formatNumber(min)),
                        value
                ));
            }
        }

        Object maxObj = rule.params().get("max");
        if (maxObj != null) {
            double max = toDouble(maxObj);
            if (numValue > max) {
                findings.add(new ValidationFinding(
                        rule.id(),
                        fieldName,
                        record.getIndex(),
                        rule.severity(),
                        String.format("Field '%s' value %s is above maximum %s",
                                fieldName, value, formatNumber(max)),
                        value
                ));
            }
        }

        return findings;
    }

    private double toDouble(Object obj) {
        if (obj instanceof Number n) {
            return n.doubleValue();
        }
        return Double.parseDouble(obj.toString());
    }

    private String formatNumber(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
