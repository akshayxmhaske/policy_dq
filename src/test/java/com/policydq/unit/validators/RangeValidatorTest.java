package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.RangeValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RangeValidatorTest {

    private RangeValidator validator;

    @BeforeEach
    void setUp() {
        validator = new RangeValidator();
    }

    private Rule rangeRule(Object min, Object max) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (min != null) params.put("min", min);
        if (max != null) params.put("max", max);
        return new Rule("age_range", "age", RuleType.RANGE, Severity.WARNING,
                "Age out of range", params);
    }

    @Test
    void testWithinRange() {
        DataRecord record = new DataRecord(0, Map.of("age", "25"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, 99));
        assertThat(findings).isEmpty();
    }

    @Test
    void testBelowMin() {
        DataRecord record = new DataRecord(0, Map.of("age", "10"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, 99));
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).message()).contains("below minimum");
    }

    @Test
    void testAboveMax() {
        DataRecord record = new DataRecord(0, Map.of("age", "150"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, 99));
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).message()).contains("above maximum");
    }

    @Test
    void testNonNumeric() {
        DataRecord record = new DataRecord(0, Map.of("age", "abc"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, 99));
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).message()).contains("not numeric");
    }

    @Test
    void testMinOnly() {
        DataRecord record = new DataRecord(0, Map.of("age", "25"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, null));
        assertThat(findings).isEmpty();
    }

    @Test
    void testMaxOnly() {
        DataRecord record = new DataRecord(0, Map.of("age", "50"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(null, 99));
        assertThat(findings).isEmpty();
    }

    @Test
    void testExactBoundary() {
        DataRecord record = new DataRecord(0, Map.of("age", "18"));
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, 99));
        assertThat(findings).isEmpty();
    }

    @Test
    void testNullSkipped() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("age", null);
        DataRecord record = new DataRecord(0, fields);
        List<ValidationFinding> findings = validator.validate(record, rangeRule(18, 99));
        assertThat(findings).isEmpty();
    }
}
