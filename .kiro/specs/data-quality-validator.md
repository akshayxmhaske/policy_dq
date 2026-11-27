# Feature Spec: Policy-Driven Data Quality Validator

## Requirements

- **REQ-1**: Support CSV and JSON input file formats via pluggable parsers
- **REQ-2**: Load validation rules from local YAML or JSON rule files
- **REQ-3**: Load validation rules from MCP-backed sources using JSON-RPC 2.0 over stdio
- **REQ-4**: Implement **required field** validation — field must be present and non-empty
- **REQ-5**: Implement **type check** validation — value must match expected type (integer, decimal, boolean, date)
- **REQ-6**: Implement **regex pattern** validation — value must match a regular expression
- **REQ-7**: Implement **numeric range** validation — value must be within min/max bounds
- **REQ-8**: Implement **uniqueness** validation — field values must be unique across all records
- **REQ-9**: Implement **cross-field** validation — comparisons between two fields in the same record (>=, <=, >, <, ==, !=)
- **REQ-10**: Generate a **console summary** printed to stdout
- **REQ-11**: Generate a **JSON report** (report.json) with all findings and summary statistics
- **REQ-12**: Generate a **Markdown report** (report.md) with tables and severity badges
- **REQ-13**: CLI must exit with **non-zero status** when findings meet or exceed a configurable severity threshold
- **REQ-14**: Expose a **Java API** (`PolicyDqApi`) completely separated from the CLI layer
- **REQ-15**: Findings must be sorted **deterministically** (severity desc → record index → rule ID → field)

---

## Design

### Architecture

Layered architecture with strict dependency flow:

```
CLI (Picocli) → API Facade (PolicyDqApi) → Engine + Reporters
                                              ↓
                              Parsers / Validators / RuleLoaders
                                              ↓
                                     Models (records, enums)
```

- **CLI layer** is a thin shell: parses arguments, delegates to `PolicyDqApi`, maps results to exit codes.
- **API layer** orchestrates the full workflow: parse → load rules → validate → report.
- **Engine layer** dispatches rules to typed validators and collects findings.
- **Model layer** contains only immutable data types (Java records, enums).

### Module Boundaries

| Package | Responsibility | Key Types |
|---------|---------------|-----------|
| `models` | Immutable data structures | `Rule`, `RuleType`, `Severity`, `DataRecord`, `DataSet`, `ValidationFinding`, `ValidationReport` |
| `parsers` | Parse input files into `DataSet` | `DataParser` (interface), `CsvDataParser`, `JsonDataParser`, `DataParserFactory` |
| `validators` | Validate records against rules | `FieldValidator` (interface), 6 implementations, `ValidationEngine` |
| `rules` | Load rules from various sources | `RuleLoader` (interface), `LocalRuleLoader`, `RuleLoaderFactory` |
| `reporters` | Generate output reports | `Reporter` (interface), `ConsoleReporter`, `JsonReporter`, `MarkdownReporter` |
| `mcp` | MCP server and client | `McpServer`, `McpRuleLoader` |
| `api` | Public API facade | `PolicyDqApi` |
| `cli` | CLI commands | `PolicyDqCli` (Picocli) |

### Validation Flow

1. CLI parses command-line arguments (input file, rules source, output dir, threshold)
2. `PolicyDqApi.validate()` is called with parsed arguments
3. `DataParserFactory` selects the appropriate parser (CSV or JSON) based on file extension
4. Parser reads the file and produces a `DataSet` (list of `DataRecord`)
5. `RuleLoaderFactory` selects the appropriate loader (local file or MCP) based on source prefix
6. Loader reads and parses rules into `List<Rule>`
7. `ValidationEngine.validate()` iterates all rules:
   - For each rule, looks up the registered `FieldValidator` by `RuleType`
   - Dataset-level validators (uniqueness) get the full `DataSet`
   - Record-level validators iterate each `DataRecord`
   - Each validator returns `List<ValidationFinding>`
8. Engine builds a `ValidationReport` with sorted findings and computed summary
9. API calls all reporters (Console, JSON, Markdown) to generate outputs
10. CLI checks `report.passesThreshold(threshold)` and returns appropriate exit code

### Report Generation Flow

1. `ValidationReport.build()` collects all findings and sorts them deterministically
2. Summary statistics are computed: counts by severity, pass rate, findings by rule
3. `ConsoleReporter.printSummary()` writes human-readable output to stdout
4. `JsonReporter.generateReport()` serializes via Jackson to `report.json`
5. `MarkdownReporter.generateReport()` builds tables and writes `report.md`

### MCP Integration Approach

- **McpServer**: Standalone Java process communicating via stdio (JSON-RPC 2.0)
  - Implements `initialize`, `resources/list`, `resources/read`, `tools/list`, `tools/call`
  - Exposes built-in rule templates as resources: `policy-dq://rules/customer`, `policy-dq://rules/order`
  - Provides `generate_rules` tool for dynamic rule generation by domain and strictness
- **McpRuleLoader**: Client that starts the MCP server process, sends JSON-RPC messages, parses rules from response
  - Triggered when rules source starts with `mcp://`
  - URI format: `mcp://<server-command>/<resource-name>`

### Design Tradeoff: Validator Dispatch Strategy

| Option | Pros | Cons |
|--------|------|------|
| **Visitor pattern** | Type-safe double dispatch | Verbose, ceremony-heavy for 6 types |
| **Reflection-based** | Auto-discovery | Fragile, no compile-time checking |
| **EnumMap dispatch** ✅ | O(1) lookup, simple, extensible | Must remember to register new validators |

**Decision**: EnumMap-based dispatch in `ValidationEngine`. The number of rule types is small and known at compile time. Adding a new type requires: (1) add enum value, (2) write validator class, (3) register in constructor. Simple and explicit.

### Design Tradeoff: Cross-Field Rule Modeling

| Option | Pros | Cons |
|--------|------|------|
| **Dedicated `CrossFieldRule` subclass** | Stronger typing for left/right fields | Breaks uniform `Rule` model, complicates serialization |
| **Params-based with generic `Rule`** ✅ | Uniform model, simple serialization | Weaker compile-time guarantees |

**Decision**: Use the same `Rule` record for all types. Cross-field rules store `left_field`, `operator`, `right_field` in the `params` map. Runtime validation provides clear error messages for missing params.

---

## Tasks

- [x] Task 1: Set up project structure with Maven, dependencies, and module layout
- [x] Task 2: Implement data models (Rule, RuleType, Severity, DataRecord, DataSet, ValidationFinding, ValidationReport)
- [x] Task 3: Implement data parsers (CsvDataParser, JsonDataParser) with DataParserFactory
- [x] Task 4: Implement validators (RequiredField, TypeCheck, Regex, Range, Uniqueness, CrossField)
- [x] Task 5: Implement ValidationEngine with EnumMap-based dispatch
- [x] Task 6: Implement rule loaders (LocalRuleLoader for YAML/JSON, McpRuleLoader)
- [x] Task 7: Implement reporters (ConsoleReporter, JsonReporter, MarkdownReporter)
- [x] Task 8: Implement MCP server with resources and tools
- [x] Task 9: Implement PolicyDqApi facade separating business logic from CLI
- [x] Task 10: Implement CLI commands (validate, summarize) with Picocli
- [x] Task 11: Write unit tests for all validators, parsers, rule loaders, and reporters
- [x] Task 12: Write integration tests for full validation flows and MCP simulation
- [x] Task 13: Create sample data (valid/invalid CSV and JSON) and sample rules (YAML and JSON)
- [x] Task 14: Write documentation (README.md, DECISIONS.md, KIRO_USAGE.md)
