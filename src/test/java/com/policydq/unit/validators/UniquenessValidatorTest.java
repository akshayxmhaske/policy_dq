package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.UniquenessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class UniquenessValidatorTest {

    private UniquenessValidator validator;
    private Rule rule;

    @BeforeEach
    void setUp() {
        validator = new UniquenessValidator();
        rule = new Rule("id_unique", "customer_id", RuleType.UNIQUENESS, Severity.ERROR,
                "ID must be unique", Map.of());
    }

    @Test
    void testAllUnique() {
        List<DataRecord> records = List.of(
                new DataRecord(0, Map.of("customer_id", "C001")),
                new DataRecord(1, Map.of("customer_id", "C002")),
                new DataRecord(2, Map.of("customer_id", "C003"))
        );
        DataSet dataSet = new DataSet("test.csv", records);

        List<ValidationFinding> findings = validator.validateDataSet(dataSet, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testDuplicateValues() {
        List<DataRecord> records = List.of(
                new DataRecord(0, Map.of("customer_id", "C001")),
                new DataRecord(1, Map.of("customer_id", "C002")),
                new DataRecord(2, Map.of("customer_id", "C001"))
        );
        DataSet dataSet = new DataSet("test.csv", records);

        List<ValidationFinding> findings = validator.validateDataSet(dataSet, rule);
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).recordIndex()).isEqualTo(2);
        assertThat(findings.get(0).message()).contains("first seen at record 0");
    }

    @Test
    void testNullsSkipped() {
        Map<String, String> nullFields = new LinkedHashMap<>();
        nullFields.put("customer_id", null);
        List<DataRecord> records = List.of(
                new DataRecord(0, nullFields),
                new DataRecord(1, Map.of("customer_id", "C001")),
                new DataRecord(2, new LinkedHashMap<>(nullFields))
        );
        DataSet dataSet = new DataSet("test.csv", records);

        List<ValidationFinding> findings = validator.validateDataSet(dataSet, rule);
        assertThat(findings).isEmpty();
    }

    @Test
    void testRequiresFullDataSet() {
        assertThat(validator.requiresFullDataSet()).isTrue();
    }

    @Test
    void testMultipleDuplicates() {
        List<DataRecord> records = List.of(
                new DataRecord(0, Map.of("customer_id", "C001")),
                new DataRecord(1, Map.of("customer_id", "C001")),
                new DataRecord(2, Map.of("customer_id", "C001"))
        );
        DataSet dataSet = new DataSet("test.csv", records);

        List<ValidationFinding> findings = validator.validateDataSet(dataSet, rule);
        assertThat(findings).hasSize(2);
    }
}
