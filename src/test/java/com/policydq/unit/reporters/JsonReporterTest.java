package com.policydq.unit.reporters;

import com.policydq.models.*;
import com.policydq.reporters.JsonReporter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JsonReporterTest {

    private JsonReporter reporter;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        reporter = new JsonReporter();
    }

    private ValidationReport buildTestReport(List<ValidationFinding> findings) {
        return ValidationReport.build("test.csv", "rules.yaml", 5, 3, findings);
    }

    @Test
    void testGenerateReport() throws Exception {
        List<ValidationFinding> findings = List.of(
                new ValidationFinding("rule1", "email", 0, Severity.ERROR,
                        "Invalid email", "bad@")
        );
        ValidationReport report = buildTestReport(findings);

        Path outputFile = reporter.generateReport(report, tempDir);
        assertThat(outputFile).exists();

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        ValidationReport loaded = mapper.readValue(outputFile.toFile(), ValidationReport.class);
        assertThat(loaded.sourceFile()).isEqualTo("test.csv");
        assertThat(loaded.findings()).hasSize(1);
        assertThat(loaded.summary().errorCount()).isEqualTo(1);
    }

    @Test
    void testOutputFileCreated() {
        ValidationReport report = buildTestReport(List.of());
        Path outputFile = reporter.generateReport(report, tempDir);
        assertThat(outputFile.getFileName().toString()).isEqualTo("report.json");
        assertThat(Files.exists(outputFile)).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void testToJsonString() {
        ValidationReport report = buildTestReport(List.of());
        String json = reporter.toJsonString(report);

        assertThat(json).contains("\"source_file\"");
        assertThat(json).contains("\"test.csv\"");
        assertThat(json).contains("\"summary\"");

        // Parse as map to verify JSON structure
        try {
            Map<String, Object> parsed = new ObjectMapper().readValue(json, Map.class);
            assertThat(parsed).containsKey("source_file");
            assertThat(parsed).containsKey("findings");
            assertThat(parsed).containsKey("summary");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
