package com.policydq.validators;

import com.policydq.models.*;

import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Validates that a field value matches a given regular expression pattern.
 */
public class RegexValidator implements FieldValidator {

    @Override
    public List<ValidationFinding> validate(DataRecord record, Rule rule) {
        String fieldName = rule.field();
        String value = record.getValue(fieldName);

        // Skip null/empty — that's the job of RequiredFieldValidator
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }

        String patternStr = rule.getRequiredStringParam("pattern");

        try {
            Pattern pattern = Pattern.compile(patternStr);
            if (!pattern.matcher(value).matches()) {
                return List.of(new ValidationFinding(
                        rule.id(),
                        fieldName,
                        record.getIndex(),
                        rule.severity(),
                        String.format("Field '%s' value '%s' does not match pattern '%s'",
                                fieldName, value, patternStr),
                        value
                ));
            }
        } catch (PatternSyntaxException e) {
            throw new IllegalArgumentException(
                    "Invalid regex pattern in rule '" + rule.id() + "': " + patternStr, e);
        }

        return Collections.emptyList();
    }
}
