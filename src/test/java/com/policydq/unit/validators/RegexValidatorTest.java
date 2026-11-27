package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.RegexValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RegexValidatorTest {

    private RegexValidator validator;
    private Rule emailRule;

    @BeforeEach
    void setUp() {
        validator = new RegexValidator();
        emailRule = new Rule("email_format", "email", RuleType.REGEX, Severity.ERROR,
                "Invalid email format",
                Map.of("pattern", "^[\\w.+-]+@[\\w-]+\\.[\\w.]+$"));
    }

    @Test
    void testMatchingPattern() {
        DataRecord record = new DataRecord(0, Map.of("email", "alice@example.com"));
        List<ValidationFinding> findings = validator.validate(record, emailRule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testNonMatchingPattern() {
        DataRecord record = new DataRecord(0, Map.of("email", "not-an-email"));
        List<ValidationFinding> findings = validator.validate(record, emailRule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).ruleId()).isEqualTo("email_format");
        assertThat(findings.get(0).actualValue()).isEqualTo("not-an-email");
    }

    @Test
    void testNullSkipped() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("email", null);
        DataRecord record = new DataRecord(0, fields);
        List<ValidationFinding> findings = validator.validate(record, emailRule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testBlankSkipped() {
        DataRecord record = new DataRecord(0, Map.of("email", ""));
        List<ValidationFinding> findings = validator.validate(record, emailRule);
        assertThat(findings).isEmpty();
    }
}
