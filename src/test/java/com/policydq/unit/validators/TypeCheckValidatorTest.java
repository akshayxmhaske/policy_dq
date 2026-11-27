package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.TypeCheckValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TypeCheckValidatorTest {

    private TypeCheckValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TypeCheckValidator();
    }

    private Rule typeRule(String expectedType) {
        return new Rule("type_check", "value", RuleType.TYPE_CHECK, Severity.ERROR,
                "Type check failed", Map.of("expected_type", expectedType));
    }

    @Test
    void testValidInteger() {
        DataRecord record = new DataRecord(0, Map.of("value", "42"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("integer"));
        assertThat(findings).isEmpty();
    }

    @Test
    void testInvalidInteger() {
        DataRecord record = new DataRecord(0, Map.of("value", "abc"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("integer"));
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).message()).contains("integer");
    }

    @Test
    void testValidDecimal() {
        DataRecord record = new DataRecord(0, Map.of("value", "3.14"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("decimal"));
        assertThat(findings).isEmpty();
    }

    @Test
    void testInvalidDecimal() {
        DataRecord record = new DataRecord(0, Map.of("value", "xyz"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("decimal"));
        assertThat(findings).hasSize(1);
    }

    @Test
    void testValidBoolean() {
        DataRecord record = new DataRecord(0, Map.of("value", "true"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("boolean"));
        assertThat(findings).isEmpty();
    }

    @Test
    void testInvalidBoolean() {
        DataRecord record = new DataRecord(0, Map.of("value", "maybe"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("boolean"));
        assertThat(findings).hasSize(1);
    }

    @Test
    void testValidDate() {
        DataRecord record = new DataRecord(0, Map.of("value", "2024-01-15"));
        List<ValidationFinding> findings = validator.validate(record, typeRule("date"));
        assertThat(findings).isEmpty();
    }

    @Test
    void testNullSkipped() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("value", null);
        DataRecord record = new DataRecord(0, fields);
        List<ValidationFinding> findings = validator.validate(record, typeRule("integer"));
        assertThat(findings).isEmpty();
    }
}
