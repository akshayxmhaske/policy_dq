package com.policydq.reporters;

import com.policydq.models.Severity;
import com.policydq.models.ValidationFinding;
import com.policydq.models.ValidationReport;

import java.io.PrintStream;

/**
 * Outputs a human-readable validation summary to the console (stdout).
 */
public class ConsoleReporter {

    private final PrintStream out;

    public ConsoleReporter() {
        this(System.out);
    }

    /**
     * Constructor for testing — allows redirecting output.
     */
    public ConsoleReporter(PrintStream out) {
        this.out = out;
    }

    /**
     * Print a summary of the validation report to the console.
     */
    public void printSummary(ValidationReport report) {
        out.println();
        out.println("═══════════════════════════════════════════════════════");
        out.println("  Policy DQ — Validation Report");
        out.println("═══════════════════════════════════════════════════════");
        out.printf("  Source:        %s%n", report.sourceFile());
        out.printf("  Rules:         %s%n", report.rulesSource());
        out.printf("  Timestamp:     %s%n", report.timestamp());
        out.printf("  Total Records: %d%n", report.totalRecords());
        out.printf("  Total Rules:   %d%n", report.totalRules());
        out.println("───────────────────────────────────────────────────────");

        ValidationReport.Summary summary = report.summary();
        out.printf("  Findings:      %d%n", summary.totalFindings());
        out.printf("    Critical:    %d%n", summary.criticalCount());
        out.printf("    Error:       %d%n", summary.errorCount());
        out.printf("    Warning:     %d%n", summary.warningCount());
        out.printf("    Info:        %d%n", summary.infoCount());
        out.printf("  Pass Rate:     %.1f%%%n", summary.passRate());
        out.println("───────────────────────────────────────────────────────");

        if (!report.findings().isEmpty()) {
            out.println("  Top Findings:");
            int limit = Math.min(report.findings().size(), 20);
            for (int i = 0; i < limit; i++) {
                ValidationFinding f = report.findings().get(i);
                String icon = getSeverityIcon(f.severity());
                out.printf("  %s [%s] Record %d, %s: %s%n",
                        icon, f.ruleId(), f.recordIndex(), f.field(), f.message());
            }
            if (report.findings().size() > limit) {
                out.printf("  ... and %d more findings%n",
                        report.findings().size() - limit);
            }
        } else {
            out.println("  ✅ All records passed validation!");
        }

        out.println("═══════════════════════════════════════════════════════");
        out.println();
    }

    private String getSeverityIcon(Severity severity) {
        return switch (severity) {
            case CRITICAL -> "🔴";
            case ERROR -> "❌";
            case WARNING -> "⚠️";
            case INFO -> "ℹ️";
        };
    }
}
