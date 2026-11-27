package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.CrossFieldValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CrossFieldValidatorTest {

    private CrossFieldValidator validator;

    @BeforeEach
    void setUp() {
        validator = new CrossFieldValidator();
    }

    private Rule crossFieldRule(String leftField, String operator, String rightField) {
        return new Rule("cross_check", null, RuleType.CROSS_FIELD, Severity.ERROR,
                "Cross-field check failed",
                Map.of("left_field", leftField, "operator", operator, "right_field", rightField));
    }

    @Test
    void testGreaterOrEqual_Pass() {
        DataRecord record = new DataRecord(0,
                Map.of("end_date", "2024-12-31", "start_date", "2024-01-01"));
        Rule rule = crossFieldRule("end_date", ">=", "start_date");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testGreaterOrEqual_Fail() {
        DataRecord record = new DataRecord(0,
                Map.of("end_date", "2024-01-01", "start_date", "2024-12-31"));
        Rule rule = crossFieldRule("end_date", ">=", "start_date");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).message()).contains("Cross-field check failed");
    }

    @Test
    void testNumericComparison() {
        DataRecord record = new DataRecord(0, Map.of("max_value", "100", "min_value", "50"));
        Rule rule = crossFieldRule("max_value", ">=", "min_value");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testDateComparison() {
        // ISO dates compare correctly as strings
        DataRecord record = new DataRecord(0,
                Map.of("end", "2025-01-31", "start", "2024-02-01"));
        Rule rule = crossFieldRule("end", ">=", "start");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testEqualOperator() {
        DataRecord record = new DataRecord(0, Map.of("field_a", "100", "field_b", "100"));
        Rule rule = crossFieldRule("field_a", "==", "field_b");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testNotEqualOperator() {
        DataRecord record = new DataRecord(0, Map.of("field_a", "100", "field_b", "200"));
        Rule rule = crossFieldRule("field_a", "!=", "field_b");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testSkipsNulls() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("end_date", null);
        fields.put("start_date", "2024-01-01");
        DataRecord record = new DataRecord(0, fields);
        Rule rule = crossFieldRule("end_date", ">=", "start_date");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testLessThanOperator() {
        DataRecord record = new DataRecord(0, Map.of("min", "10", "max", "100"));
        Rule rule = crossFieldRule("min", "<", "max");
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }
}
