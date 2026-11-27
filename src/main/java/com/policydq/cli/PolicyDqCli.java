package com.policydq.cli;

import com.policydq.api.PolicyDqApi;
import com.policydq.models.Severity;
import com.policydq.models.ValidationReport;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Main CLI entry point for Policy DQ.
 *
 * <p>Commands:
 * <ul>
 *   <li>{@code validate} — Validate a data file against rules</li>
 *   <li>{@code summarize} — Display a summary of an existing report</li>
 * </ul>
 */
@Command(
        name = "policy-dq",
        mixinStandardHelpOptions = true,
        version = "policy-dq 1.0.0",
        description = "Policy-driven data quality validator for structured data files.",
        subcommands = {
                PolicyDqCli.ValidateCommand.class,
                PolicyDqCli.SummarizeCommand.class
        }
)
public class PolicyDqCli implements Runnable {

    @Override
    public void run() {
        // If no subcommand is given, print usage
        CommandLine.usage(this, System.out);
    }

    /**
     * Validate a data file against a set of rules.
     */
    @Command(
            name = "validate",
            description = "Validate an input data file against policy rules.",
            mixinStandardHelpOptions = true
    )
    static class ValidateCommand implements Callable<Integer> {

        @Parameters(
                index = "0",
                description = "Path to the input data file (CSV or JSON)."
        )
        private Path inputFile;

        @Option(
                names = {"--rules", "-r"},
                required = true,
                description = "Path to rules file (YAML/JSON) or MCP URI (mcp://...)."
        )
        private String rulesSource;

        @Option(
                names = {"--output-dir", "-o"},
                defaultValue = "./output",
                description = "Directory for generated reports. Default: ${DEFAULT-VALUE}"
        )
        private Path outputDir;

        @Option(
                names = {"--threshold", "-t"},
                defaultValue = "error",
                description = "Severity threshold for non-zero exit. " +
                        "Values: info, warning, error, critical. Default: ${DEFAULT-VALUE}"
        )
        private String threshold;

        @Override
        public Integer call() {
            try {
                PolicyDqApi api = new PolicyDqApi();
                ValidationReport report = api.validate(inputFile, rulesSource, outputDir);

                Severity severityThreshold = Severity.fromString(threshold);
                if (!report.passesThreshold(severityThreshold)) {
                    System.err.printf("Validation FAILED: findings at or above '%s' threshold%n",
                            severityThreshold.getLabel());
                    return 1;
                }

                System.out.println("Validation PASSED.");
                return 0;

            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                return 2;
            }
        }
    }

    /**
     * Summarize an existing JSON validation report.
     */
    @Command(
            name = "summarize",
            description = "Display a summary of an existing JSON validation report.",
            mixinStandardHelpOptions = true
    )
    static class SummarizeCommand implements Callable<Integer> {

        @Parameters(
                index = "0",
                description = "Path to the JSON report file."
        )
        private Path reportFile;

        @Override
        public Integer call() {
            try {
                PolicyDqApi api = new PolicyDqApi();
                api.summarize(reportFile);
                return 0;
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                return 2;
            }
        }
    }

    /**
     * Main entry point.
     */
    public static void main(String[] args) {
        int exitCode = new CommandLine(new PolicyDqCli()).execute(args);
        System.exit(exitCode);
    }
}
