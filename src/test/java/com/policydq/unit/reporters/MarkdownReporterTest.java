package com.policydq.unit.reporters;

import com.policydq.models.*;
import com.policydq.reporters.MarkdownReporter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MarkdownReporterTest {

    private MarkdownReporter reporter;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        reporter = new MarkdownReporter();
    }

    private ValidationReport buildTestReport(List<ValidationFinding> findings) {
        return ValidationReport.build("test.csv", "rules.yaml", 5, 3, findings);
    }

    @Test
    void testRenderWithFindings() {
        List<ValidationFinding> findings = List.of(
                new ValidationFinding("rule1", "email", 0, Severity.ERROR,
                        "Invalid email", "bad@"),
                new ValidationFinding("rule2", "age", 1, Severity.WARNING,
                        "Age out of range", "150")
        );

        String markdown = reporter.render(buildTestReport(findings));

        assertThat(markdown).contains("# Policy DQ — Validation Report");
        assertThat(markdown).contains("## Detailed Findings");
        assertThat(markdown).contains("rule1");
        assertThat(markdown).contains("rule2");
        assertThat(markdown).contains("❌ ERROR");
        assertThat(markdown).contains("⚠️ WARNING");
    }

    @Test
    void testRenderNoFindings() {
        String markdown = reporter.render(buildTestReport(List.of()));

        assertThat(markdown).contains("All records passed validation");
        assertThat(markdown).doesNotContain("## Detailed Findings");
    }

    @Test
    void testGenerateReport() throws Exception {
        ValidationReport report = buildTestReport(List.of());
        Path outputFile = reporter.generateReport(report, tempDir);

        assertThat(outputFile).exists();
        assertThat(outputFile.getFileName().toString()).isEqualTo("report.md");

        String content = Files.readString(outputFile);
        assertThat(content).isNotBlank();
        assertThat(content).contains("Policy DQ");
    }

    @Test
    void testContainsSummaryTable() {
        List<ValidationFinding> findings = List.of(
                new ValidationFinding("rule1", "email", 0, Severity.ERROR,
                        "Invalid email", "bad@")
        );

        String markdown = reporter.render(buildTestReport(findings));

        assertThat(markdown).contains("## Overview");
        assertThat(markdown).contains("## Summary");
        assertThat(markdown).contains("| Total Findings |");
        assertThat(markdown).contains("**Pass Rate**");
    }
}
