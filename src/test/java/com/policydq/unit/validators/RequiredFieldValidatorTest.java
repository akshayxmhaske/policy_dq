package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.RequiredFieldValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RequiredFieldValidatorTest {

    private RequiredFieldValidator validator;
    private Rule rule;

    @BeforeEach
    void setUp() {
        validator = new RequiredFieldValidator();
        rule = new Rule("name_required", "name", RuleType.REQUIRED, Severity.ERROR,
                "Name is required", Map.of());
    }

    @Test
    void testValidNonEmptyField() {
        DataRecord record = new DataRecord(0, Map.of("name", "Alice"));
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testNullField() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", null);
        DataRecord record = new DataRecord(0, fields);

        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).ruleId()).isEqualTo("name_required");
        assertThat(findings.get(0).field()).isEqualTo("name");
        assertThat(findings.get(0).recordIndex()).isEqualTo(0);
    }

    @Test
    void testBlankField() {
        DataRecord record = new DataRecord(1, Map.of("name", "   "));
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).severity()).isEqualTo(Severity.ERROR);
    }

    @Test
    void testMissingField() {
        DataRecord record = new DataRecord(2, Map.of("email", "test@test.com"));
        List<ValidationFinding> findings = validator.validate(record, rule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).message()).contains("name");
    }

    @Test
    void testSeverityPreserved() {
        Rule warningRule = new Rule("warn_rule", "name", RuleType.REQUIRED, Severity.WARNING,
                "Name is recommended", Map.of());
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", null);
        DataRecord record = new DataRecord(0, fields);

        List<ValidationFinding> findings = validator.validate(record, warningRule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).severity()).isEqualTo(Severity.WARNING);
    }
}
