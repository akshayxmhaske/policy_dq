package com.policydq.models;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Aggregated validation report containing all findings and summary statistics.
 */
public record ValidationReport(
        @JsonProperty("source_file") String sourceFile,
        @JsonProperty("rules_source") String rulesSource,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("total_records") int totalRecords,
        @JsonProperty("total_rules") int totalRules,
        @JsonProperty("findings") List<ValidationFinding> findings,
        @JsonProperty("summary") Summary summary
) {
    /**
     * Summary statistics for a validation report.
     */
    public record Summary(
            @JsonProperty("total_findings") int totalFindings,
            @JsonProperty("critical_count") int criticalCount,
            @JsonProperty("error_count") int errorCount,
            @JsonProperty("warning_count") int warningCount,
            @JsonProperty("info_count") int infoCount,
            @JsonProperty("pass_rate") double passRate,
            @JsonProperty("findings_by_rule") Map<String, Integer> findingsByRule
    ) {}

    /**
     * Build a report from a list of findings.
     */
    public static ValidationReport build(
            String sourceFile,
            String rulesSource,
            int totalRecords,
            int totalRules,
            List<ValidationFinding> findings
    ) {
        List<ValidationFinding> sorted = findings.stream()
                .sorted()
                .collect(Collectors.toList());

        Map<Severity, Long> bySeverity = sorted.stream()
                .collect(Collectors.groupingBy(ValidationFinding::severity, Collectors.counting()));

        Map<String, Integer> byRule = sorted.stream()
                .collect(Collectors.groupingBy(
                        ValidationFinding::ruleId,
                        TreeMap::new,
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)
                ));

        int totalFindings = sorted.size();
        int errorAndAbove = (int) sorted.stream()
                .filter(f -> f.severity().meetsThreshold(Severity.ERROR))
                .count();

        double passRate = totalRecords == 0 ? 100.0 :
                Math.round((1.0 - (double) errorAndAbove / totalRecords) * 10000.0) / 100.0;

        Summary summary = new Summary(
                totalFindings,
                bySeverity.getOrDefault(Severity.CRITICAL, 0L).intValue(),
                bySeverity.getOrDefault(Severity.ERROR, 0L).intValue(),
                bySeverity.getOrDefault(Severity.WARNING, 0L).intValue(),
                bySeverity.getOrDefault(Severity.INFO, 0L).intValue(),
                passRate,
                byRule
        );

        return new ValidationReport(
                sourceFile,
                rulesSource,
                Instant.now(),
                totalRecords,
                totalRules,
                Collections.unmodifiableList(sorted),
                summary
        );
    }

    /**
     * Check if validation passed at a given severity threshold.
     * Returns true if no findings meet or exceed the threshold.
     */
    public boolean passesThreshold(Severity threshold) {
        return findings.stream()
                .noneMatch(f -> f.severity().meetsThreshold(threshold));
    }
}
