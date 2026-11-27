package com.policydq.validators;

import com.policydq.models.*;

import java.util.Collections;
import java.util.List;

/**
 * Validates cross-field relationships within a single record.
 *
 * <p>Supported operators:
 * <ul>
 *   <li>{@code >=} — left field must be greater than or equal to right field</li>
 *   <li>{@code <=} — left field must be less than or equal to right field</li>
 *   <li>{@code >}  — left field must be greater than right field</li>
 *   <li>{@code <}  — left field must be less than right field</li>
 *   <li>{@code ==} — left field must equal right field</li>
 *   <li>{@code !=} — left field must not equal right field</li>
 * </ul>
 *
 * <p>Comparison is performed as numeric if both values parse as numbers,
 * otherwise as lexicographic string comparison (suitable for ISO dates).</p>
 */
public class CrossFieldValidator implements FieldValidator {

    @Override
    public List<ValidationFinding> validate(DataRecord record, Rule rule) {
        String leftField = rule.getRequiredStringParam("left_field");
        String operator = rule.getRequiredStringParam("operator");
        String rightField = rule.getRequiredStringParam("right_field");

        String leftValue = record.getValue(leftField);
        String rightValue = record.getValue(rightField);

        // Skip if either value is missing
        if (leftValue == null || leftValue.isBlank()
                || rightValue == null || rightValue.isBlank()) {
            return Collections.emptyList();
        }

        boolean satisfied = compare(leftValue.trim(), operator, rightValue.trim());

        if (!satisfied) {
            return List.of(new ValidationFinding(
                    rule.id(),
                    leftField + ", " + rightField,
                    record.getIndex(),
                    rule.severity(),
                    String.format("Cross-field check failed: %s ('%s') %s %s ('%s')",
                            leftField, leftValue, operator, rightField, rightValue),
                    leftValue + " " + operator + " " + rightValue
            ));
        }

        return Collections.emptyList();
    }

    private boolean compare(String left, String operator, String right) {
        int cmp = smartCompare(left, right);

        return switch (operator) {
            case ">=" -> cmp >= 0;
            case "<=" -> cmp <= 0;
            case ">" -> cmp > 0;
            case "<" -> cmp < 0;
            case "==" -> cmp == 0;
            case "!=" -> cmp != 0;
            default -> throw new IllegalArgumentException(
                    "Unsupported cross-field operator: " + operator
                            + ". Supported: >=, <=, >, <, ==, !=");
        };
    }

    /**
     * Compare two values: numeric if both parse as numbers, otherwise lexicographic.
     */
    private int smartCompare(String left, String right) {
        try {
            double leftNum = Double.parseDouble(left);
            double rightNum = Double.parseDouble(right);
            return Double.compare(leftNum, rightNum);
        } catch (NumberFormatException e) {
            // Fall back to string comparison (works for ISO dates: "2024-01-15" etc.)
            return left.compareTo(right);
        }
    }
}
