package com.policydq.unit.validators;

import com.policydq.models.*;
import com.policydq.validators.ValidationEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationEngineTest {

    private ValidationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new ValidationEngine();
    }

    private DataSet createDataSet(List<DataRecord> records) {
        return new DataSet("test.csv", records);
    }

    @Test
    void testEmptyRules() {
        DataSet dataSet = createDataSet(List.of(
                new DataRecord(0, Map.of("name", "Alice"))
        ));
        ValidationReport report = engine.validate(dataSet, List.of(), "empty_rules");
        assertThat(report.findings()).isEmpty();
        assertThat(report.summary().totalFindings()).isEqualTo(0);
    }

    @Test
    void testMultipleRules() {
        DataSet dataSet = createDataSet(List.of(
                new DataRecord(0, Map.of("name", "Alice", "age", "25")),
                new DataRecord(1, Map.of("name", "", "age", "abc"))
        ));

        List<Rule> rules = List.of(
                new Rule("name_req", "name", RuleType.REQUIRED, Severity.ERROR,
                        "Name required", Map.of()),
                new Rule("age_type", "age", RuleType.TYPE_CHECK, Severity.ERROR,
                        "Age must be integer", Map.of("expected_type", "integer"))
        );

        ValidationReport report = engine.validate(dataSet, rules, "test_rules");
        // Record 1: name is blank (required fails) + age is "abc" (type check fails)
        assertThat(report.findings()).hasSize(2);
        assertThat(report.summary().errorCount()).isEqualTo(2);
    }

    @Test
    void testReportSummary() {
        DataSet dataSet = createDataSet(List.of(
                new DataRecord(0, Map.of("name", "Alice", "age", "10")),
                new DataRecord(1, Map.of("name", "Bob", "age", "150"))
        ));

        List<Rule> rules = List.of(
                new Rule("age_range", "age", RuleType.RANGE, Severity.WARNING,
                        "Age out of range", Map.of("min", 18, "max", 99))
        );

        ValidationReport report = engine.validate(dataSet, rules, "test_rules");
        assertThat(report.summary().warningCount()).isEqualTo(2);
        assertThat(report.summary().errorCount()).isEqualTo(0);
        assertThat(report.totalRecords()).isEqualTo(2);
        assertThat(report.totalRules()).isEqualTo(1);
    }

    @Test
    void testDeterministicOrdering() {
        DataSet dataSet = createDataSet(List.of(
                new DataRecord(0, Map.of("a", "x", "b", "y")),
                new DataRecord(1, Map.of("a", "", "b", ""))
        ));

        List<Rule> rules = List.of(
                new Rule("b_req", "b", RuleType.REQUIRED, Severity.WARNING,
                        "B required", Map.of()),
                new Rule("a_req", "a", RuleType.REQUIRED, Severity.ERROR,
                        "A required", Map.of())
        );

        ValidationReport report = engine.validate(dataSet, rules, "test_rules");
        // Findings should be sorted: ERROR first (a_req), then WARNING (b_req)
        assertThat(report.findings()).hasSize(2);
        assertThat(report.findings().get(0).severity()).isEqualTo(Severity.ERROR);
        assertThat(report.findings().get(1).severity()).isEqualTo(Severity.WARNING);
    }

    @Test
    void testPassesThreshold() {
        DataSet dataSet = createDataSet(List.of(
                new DataRecord(0, Map.of("age", "10"))
        ));

        List<Rule> rules = List.of(
                new Rule("age_range", "age", RuleType.RANGE, Severity.WARNING,
                        "Age out of range", Map.of("min", 18, "max", 99))
        );

        ValidationReport report = engine.validate(dataSet, rules, "test_rules");
        assertThat(report.passesThreshold(Severity.ERROR)).isTrue();
        assertThat(report.passesThreshold(Severity.WARNING)).isFalse();
    }
}
