package com.policydq.validators;

import com.policydq.models.*;

import java.util.Collections;
import java.util.List;

/**
 * Validates that a required field is present and non-empty.
 */
public class RequiredFieldValidator implements FieldValidator {

    @Override
    public List<ValidationFinding> validate(DataRecord record, Rule rule) {
        String fieldName = rule.field();
        String value = record.getValue(fieldName);

        if (value == null || value.isBlank()) {
            return List.of(new ValidationFinding(
                    rule.id(),
                    fieldName,
                    record.getIndex(),
                    rule.severity(),
                    String.format("Field '%s' is required but is missing or empty", fieldName),
                    value
            ));
        }

        return Collections.emptyList();
    }
}
