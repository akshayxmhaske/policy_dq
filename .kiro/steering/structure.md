# Project Structure — Policy DQ

## Folder Layout

```
policy_dq/
├── pom.xml                          # Maven build configuration
├── src/
│   ├── main/java/com/policydq/
│   │   ├── api/                     # Public API facade
│   │   │   └── PolicyDqApi.java
│   │   ├── cli/                     # CLI commands (Picocli)
│   │   │   └── PolicyDqCli.java
│   │   ├── mcp/                     # MCP server and client
│   │   │   ├── McpServer.java
│   │   │   └── McpRuleLoader.java
│   │   ├── models/                  # Immutable data types
│   │   │   ├── DataRecord.java
│   │   │   ├── DataSet.java
│   │   │   ├── Rule.java
│   │   │   ├── RuleType.java
│   │   │   ├── Severity.java
│   │   │   ├── ValidationFinding.java
│   │   │   └── ValidationReport.java
│   │   ├── parsers/                 # Data file parsers
│   │   │   ├── CsvDataParser.java
│   │   │   ├── DataParseException.java
│   │   │   ├── DataParser.java
│   │   │   ├── DataParserFactory.java
│   │   │   └── JsonDataParser.java
│   │   ├── reporters/               # Report generators
│   │   │   ├── ConsoleReporter.java
│   │   │   ├── JsonReporter.java
│   │   │   ├── MarkdownReporter.java
│   │   │   ├── ReportException.java
│   │   │   └── Reporter.java
│   │   ├── rules/                   # Rule loaders
│   │   │   ├── LocalRuleLoader.java
│   │   │   ├── RuleLoadException.java
│   │   │   ├── RuleLoader.java
│   │   │   └── RuleLoaderFactory.java
│   │   └── validators/              # Validation implementations
│   │       ├── CrossFieldValidator.java
│   │       ├── FieldValidator.java
│   │       ├── RangeValidator.java
│   │       ├── RegexValidator.java
│   │       ├── RequiredFieldValidator.java
│   │       ├── TypeCheckValidator.java
│   │       ├── UniquenessValidator.java
│   │       └── ValidationEngine.java
│   └── test/java/com/policydq/
│       ├── unit/                    # Unit tests
│       │   ├── parsers/
│       │   ├── reporters/
│       │   ├── rules/
│       │   └── validators/
│       └── integration/             # Integration tests
├── sample_data/                     # Sample input datasets
├── sample_rules/                    # Sample rule definitions
├── .kiro/
│   ├── specs/                       # Feature specifications
│   ├── steering/                    # Steering files
│   └── hooks/                       # Automation hooks
├── README.md
├── DECISIONS.md
└── KIRO_USAGE.md
```

## Module Boundaries

Each package has a **single responsibility** and exposes a clear interface:

- `models` — Pure data, no logic beyond construction validation and comparison
- `parsers` — Only data parsing; no validation or reporting
- `validators` — Only validation; no data loading or reporting
- `rules` — Only rule loading and parsing; no validation logic
- `reporters` — Only report generation; no validation logic
- `mcp` — Only MCP protocol; delegates to rules package for parsing
- `api` — Orchestration only; no direct implementation of parsing/validation/reporting
- `cli` — Argument parsing only; delegates entirely to `api`

## Naming Conventions

- **Classes**: PascalCase (`ValidationEngine`, `CsvDataParser`)
- **Methods**: camelCase (`validateDataSet`, `getParser`)
- **Constants**: UPPER_SNAKE_CASE (`MAPPER`, `PARSERS`)
- **Packages**: lowercase single word (`models`, `parsers`, `validators`)
- **Test classes**: `*Test.java` for unit tests, `*IT.java` for integration tests
- **Exceptions**: `*Exception.java` per module (`DataParseException`, `RuleLoadException`)

## Test Layout

- Unit tests mirror source structure under `src/test/java/com/policydq/unit/`
- Integration tests live under `src/test/java/com/policydq/integration/`
- Test utilities (shared builders, fixtures) go in test-scoped helper classes
- Use `@TempDir` for file-based tests; never write to fixed paths
