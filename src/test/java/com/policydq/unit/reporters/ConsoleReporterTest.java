package com.policydq.unit.reporters;

import com.policydq.models.*;
import com.policydq.reporters.ConsoleReporter;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConsoleReporterTest {

    private ValidationReport buildTestReport(List<ValidationFinding> findings) {
        return ValidationReport.build("test.csv", "rules.yaml", 5, 3, findings);
    }

    @Test
    void testPrintSummary() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(baos);
        ConsoleReporter reporter = new ConsoleReporter(ps);

        List<ValidationFinding> findings = List.of(
                new ValidationFinding("rule1", "email", 0, Severity.ERROR,
                        "Invalid email", "bad@")
        );

        reporter.printSummary(buildTestReport(findings));
        String output = baos.toString();

        assertThat(output).contains("Policy DQ");
        assertThat(output).contains("test.csv");
        assertThat(output).contains("Findings:");
        assertThat(output).contains("rule1");
    }

    @Test
    void testPrintSummaryNoFindings() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(baos);
        ConsoleReporter reporter = new ConsoleReporter(ps);

        reporter.printSummary(buildTestReport(List.of()));
        String output = baos.toString();

        assertThat(output).contains("passed validation");
    }
}
