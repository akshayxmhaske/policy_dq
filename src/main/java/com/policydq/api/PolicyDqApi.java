package com.policydq.api;

import com.policydq.models.*;
import com.policydq.parsers.DataParserFactory;
import com.policydq.reporters.ConsoleReporter;
import com.policydq.reporters.JsonReporter;
import com.policydq.reporters.MarkdownReporter;
import com.policydq.rules.RuleLoaderFactory;
import com.policydq.validators.ValidationEngine;

import java.nio.file.Path;
import java.util.List;

/**
 * Public API facade for the Policy DQ validation engine.
 *
 * <p>This class provides a clean, testable API that separates business logic
 * from the CLI layer. All validation workflows should go through this API.</p>
 *
 * <p>Example usage:
 * <pre>
 * PolicyDqApi api = new PolicyDqApi();
 * ValidationReport report = api.validate(
 *     Path.of("data.csv"),
 *     "rules.yaml",
 *     Path.of("output")
 * );
 * boolean passed = report.passesThreshold(Severity.ERROR);
 * </pre>
 */
public class PolicyDqApi {

    private final ValidationEngine engine;
    private final ConsoleReporter consoleReporter;
    private final JsonReporter jsonReporter;
    private final MarkdownReporter markdownReporter;

    public PolicyDqApi() {
        this.engine = new ValidationEngine();
        this.consoleReporter = new ConsoleReporter();
        this.jsonReporter = new JsonReporter();
        this.markdownReporter = new MarkdownReporter();
    }

    /**
     * Constructor for testing with custom console output.
     */
    public PolicyDqApi(java.io.PrintStream consoleOut) {
        this.engine = new ValidationEngine();
        this.consoleReporter = new ConsoleReporter(consoleOut);
        this.jsonReporter = new JsonReporter();
        this.markdownReporter = new MarkdownReporter();
    }

    /**
     * Full validation workflow: parse data, load rules, validate, and generate reports.
     *
     * @param inputFile  Path to the input data file (CSV or JSON).
     * @param rulesSource Path to rules file or MCP URI.
     * @param outputDir  Directory for generated reports.
     * @return The validation report.
     */
    public ValidationReport validate(Path inputFile, String rulesSource, Path outputDir) {
        // 1. Parse the input data
        DataSet dataSet = DataParserFactory.getParser(inputFile).parse(inputFile);

        // 2. Load the rules
        List<Rule> rules = RuleLoaderFactory.getLoader(rulesSource).loadRules(rulesSource);

        // 3. Run validation
        ValidationReport report = engine.validate(dataSet, rules, rulesSource);

        // 4. Print console summary
        consoleReporter.printSummary(report);

        // 5. Generate reports
        if (outputDir != null) {
            jsonReporter.generateReport(report, outputDir);
            markdownReporter.generateReport(report, outputDir);
        }

        return report;
    }

    /**
     * Validate data without generating file reports (for programmatic use).
     *
     * @param inputFile   Path to the input data file.
     * @param rulesSource Path to rules file or MCP URI.
     * @return The validation report.
     */
    public ValidationReport validateOnly(Path inputFile, String rulesSource) {
        DataSet dataSet = DataParserFactory.getParser(inputFile).parse(inputFile);
        List<Rule> rules = RuleLoaderFactory.getLoader(rulesSource).loadRules(rulesSource);
        return engine.validate(dataSet, rules, rulesSource);
    }

    /**
     * Validate a pre-parsed dataset against pre-loaded rules.
     *
     * @param dataSet     The dataset to validate.
     * @param rules       The rules to apply.
     * @param rulesSource Description of where the rules came from.
     * @return The validation report.
     */
    public ValidationReport validate(DataSet dataSet, List<Rule> rules, String rulesSource) {
        return engine.validate(dataSet, rules, rulesSource);
    }

    /**
     * Load and display a summary of an existing JSON report.
     *
     * @param reportPath Path to a JSON report file.
     */
    public ValidationReport summarize(Path reportPath) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper =
                    new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());

            ValidationReport report = mapper.readValue(
                    reportPath.toFile(), ValidationReport.class);
            consoleReporter.printSummary(report);
            return report;
        } catch (Exception e) {
            throw new RuntimeException("Failed to read report: " + reportPath, e);
        }
    }

    /**
     * Parse a data file into a DataSet.
     */
    public DataSet parseData(Path inputFile) {
        return DataParserFactory.getParser(inputFile).parse(inputFile);
    }

    /**
     * Load rules from a source.
     */
    public List<Rule> loadRules(String rulesSource) {
        return RuleLoaderFactory.getLoader(rulesSource).loadRules(rulesSource);
    }

    /**
     * Generate a JSON report from a validation report.
     */
    public Path generateJsonReport(ValidationReport report, Path outputDir) {
        return jsonReporter.generateReport(report, outputDir);
    }

    /**
     * Generate a Markdown report from a validation report.
     */
    public Path generateMarkdownReport(ValidationReport report, Path outputDir) {
        return markdownReporter.generateReport(report, outputDir);
    }

    /**
     * Get the validation engine for custom validator registration.
     */
    public ValidationEngine getEngine() {
        return engine;
    }
}
