# Policy DQ — Data Quality Validator

A **policy-driven data quality validation engine** for structured data files. Validates CSV and JSON datasets against configurable business rules loaded from local files or MCP servers, generates detailed reports in JSON and Markdown formats, and provides exit codes for CI/CD pipeline integration.

## Features

- **CSV and JSON input** — Automatic format detection by file extension
- **Six rule types** — required, type_check, regex, range, uniqueness, cross_field
- **Flexible rule sources** — Local YAML/JSON files or MCP-backed servers
- **Three output formats** — Console summary, JSON report, Markdown report
- **Configurable thresholds** — CLI exits non-zero when findings exceed severity threshold
- **Clean Java API** — Business logic fully separated from CLI for programmatic use
- **Deterministic output** — Same input always produces the same report (except timestamp)

## Prerequisites

- **Java 17+** (tested with Java 17, 21, and 25)
- **Maven 3.8+**

## Setup

```bash
git clone <repo-url>
cd policy_dq
mvn clean install
```

This compiles the project, runs all tests, and produces a fat JAR at `target/policy-dq-1.0.0.jar`.

## Running the CLI

### Validate a Data File

```bash
# Validate CSV data against YAML rules
java -jar target/policy-dq-1.0.0.jar validate sample_data/valid_customers.csv \
  --rules sample_rules/customer_rules.yaml \
  --output-dir ./output

# Validate with error threshold (exit 1 if any ERROR-level findings)
java -jar target/policy-dq-1.0.0.jar validate sample_data/invalid_customers.csv \
  --rules sample_rules/customer_rules.yaml \
  --output-dir ./output \
  --threshold error

# Validate JSON data
java -jar target/policy-dq-1.0.0.jar validate sample_data/valid_customers.json \
  --rules sample_rules/customer_rules.json \
  --output-dir ./output

# Use MCP-backed rules
java -jar target/policy-dq-1.0.0.jar validate sample_data/valid_customers.csv \
  --rules "mcp://java -cp target/policy-dq-1.0.0.jar com.policydq.mcp.McpServer/customer"
```

### Summarize an Existing Report

```bash
java -jar target/policy-dq-1.0.0.jar summarize output/report.json
```

### CLI Options

| Option | Short | Description | Default |
|--------|-------|-------------|---------|
| `--rules` | `-r` | Path to rules file or MCP URI | (required) |
| `--output-dir` | `-o` | Directory for generated reports | `./output` |
| `--threshold` | `-t` | Severity threshold for non-zero exit | `error` |
| `--help` | `-h` | Show help | — |
| `--version` | `-V` | Show version | — |

### Exit Codes

| Code | Meaning |
|------|---------|
| 0 | Validation passed (no findings at or above threshold) |
| 1 | Validation failed (findings at or above threshold) |
| 2 | Error (invalid arguments, file not found, etc.) |

## Running Tests

```bash
# Run unit tests only
mvn test

# Run unit + integration tests
mvn verify

# Run a specific test class
mvn test -Dtest=RequiredFieldValidatorTest

# Run with verbose output
mvn test -Dsurefire.useFile=false
```

## MCP Integration

### Overview

The project includes a fully functional MCP server (`McpServer.java`) that communicates via stdio using JSON-RPC 2.0. It serves validation rule templates as MCP resources and provides a tool for dynamic rule generation.

### Built-in Rule Templates

| Template | Resource URI | Description |
|----------|-------------|-------------|
| `customer` | `policy-dq://rules/customer` | Customer data validation (required fields, email format, age range, uniqueness) |
| `order` | `policy-dq://rules/order` | Order data validation (required fields, amount range, date ordering) |

### Starting the MCP Server Standalone

```bash
java -cp target/policy-dq-1.0.0.jar com.policydq.mcp.McpServer
```

The server reads JSON-RPC messages from stdin and writes responses to stdout.

### Kiro MCP Configuration

Add to `.kiro/settings.json`:

```json
{
  "mcpServers": {
    "policy-dq": {
      "command": "java",
      "args": ["-cp", "target/policy-dq-1.0.0.jar", "com.policydq.mcp.McpServer"]
    }
  }
}
```

### MCP Protocol Details

The server implements:
- `initialize` — Handshake with protocol version and capabilities
- `resources/list` — Lists available rule templates
- `resources/read` — Returns rules for a specific template
- `tools/list` — Lists available tools (generate_rules)
- `tools/call` — Generates rules for a specified domain and strictness level

## Java API Usage

```java
import com.policydq.api.PolicyDqApi;
import com.policydq.models.*;

// Full validation workflow
PolicyDqApi api = new PolicyDqApi();
ValidationReport report = api.validate(
    Path.of("data.csv"),
    "rules.yaml",
    Path.of("output")
);

// Check if validation passed
boolean passed = report.passesThreshold(Severity.ERROR);

// Programmatic validation without file output
ValidationReport report = api.validateOnly(
    Path.of("data.json"),
    "rules.yaml"
);

// Access findings
for (ValidationFinding finding : report.findings()) {
    System.out.printf("[%s] %s: %s%n",
        finding.severity(), finding.field(), finding.message());
}
```

## Project Structure

```
policy_dq/
├── pom.xml
├── src/main/java/com/policydq/
│   ├── api/          — Public API facade (PolicyDqApi)
│   ├── cli/          — CLI commands (Picocli)
│   ├── mcp/          — MCP server and rule loader
│   ├── models/       — Data types (Rule, DataRecord, ValidationReport, etc.)
│   ├── parsers/      — CSV and JSON parsers
│   ├── reporters/    — Console, JSON, and Markdown reporters
│   ├── rules/        — Rule loaders (local file, MCP)
│   └── validators/   — Validation implementations
├── src/test/java/com/policydq/
│   ├── unit/         — Unit tests for each module
│   └── integration/  — End-to-end integration tests
├── sample_data/      — Example CSV and JSON datasets
├── sample_rules/     — Example YAML and JSON rule files
├── .kiro/            — Kiro specs, steering, and hooks
├── README.md
├── DECISIONS.md
└── KIRO_USAGE.md
```

## Assumptions & Limitations

- **CSV must have a header row** — The first row defines field names
- **JSON must be an array of objects** — Each object is one record
- **Cross-field comparison** — Numeric if both values parse as numbers, otherwise lexicographic (works for ISO dates)
- **MCP server is single-threaded** — Designed for sequential request handling
- **Empty strings treated as null** — In CSV, empty cells are treated as missing values
- **No remote URL-based rule loading** — Only local file paths and MCP URIs are supported
- **No schema evolution** — Rules file format is fixed; no migration support
