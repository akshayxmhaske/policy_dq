# Architecture Decisions

## 1. Java 17 Instead of Python

The assignment originally specified Python 3.11+. We switched to Java per user request.

**Why Java 17:**
- Records, sealed classes, switch expressions, text blocks — modern language features
- Static typing eliminates entire categories of runtime bugs
- Strong IDE support for refactoring and navigation
- Maven ecosystem is well-suited for structured enterprise projects
- Java 17 is an LTS release with broad industry support

**Trade-off:** Java is more verbose than Python. However, records reduce boilerplate significantly, and static typing provides stronger guarantees.

## 2. Maven over Gradle

**Decision:** Maven with `pom.xml`.

**Reasoning:**
- Declarative XML configuration is more predictable and widely understood
- Shade plugin for fat JAR creation is straightforward
- Surefire/Failsafe split for unit/integration tests is built-in
- Better IDE integration (IntelliJ, Eclipse, VS Code)

**Alternative considered:** Gradle with Kotlin DSL would provide more flexibility and shorter build files, but Maven's predictability was preferred for this scope.

## 3. Picocli for CLI Framework

**Decision:** Picocli 4.7.x for command-line parsing.

**Reasoning:**
- Purpose-built for Java CLI applications
- Annotation-driven: minimal boilerplate, automatic help generation
- Support for subcommands, type conversion, default values
- Well-documented and actively maintained

**Alternative considered:** Spring Shell — too heavyweight for a focused CLI tool. Apache Commons CLI — lower-level, more manual wiring needed.

## 4. Java Records for Data Models

**Decision:** Use `record` types for all immutable data classes.

**Models as records:**
- `Rule(id, field, type, severity, message, params)`
- `ValidationFinding(ruleId, field, recordIndex, severity, message, actualValue)`
- `ValidationReport(sourceFile, rulesSource, timestamp, totalRecords, totalRules, findings, summary)`

**Reasoning:**
- Automatic `equals()`, `hashCode()`, `toString()`
- Immutable by design — no accidental mutation
- Compact syntax — less code than traditional classes

**Alternative considered:** Lombok `@Value` classes — adds a dependency for what records already provide natively.

## 5. EnumMap-Based Validator Dispatch

**Decision:** `ValidationEngine` uses `EnumMap<RuleType, FieldValidator>` to map rule types to validator implementations.

```java
validatorRegistry.put(RuleType.REQUIRED, new RequiredFieldValidator());
validatorRegistry.put(RuleType.REGEX, new RegexValidator());
// ...
```

**Reasoning:**
- O(1) lookup, type-safe, no reflection
- Easy to extend: add enum value + validator class + register
- Explicit and readable

**Alternatives considered:**
- Visitor pattern: type-safe double dispatch, but overly verbose for 6 types
- Reflection-based discovery: auto-registers validators but fragile and hard to debug

## 6. Params Map for Cross-Field Rules

**Decision:** Cross-field rules use the same `Rule` record as all other rules, with `left_field`, `operator`, and `right_field` stored in the `params` map.

**Reasoning:**
- Uniform data model — all rules are `Rule` records
- Simple JSON/YAML serialization without polymorphic type handling
- Runtime validation catches missing params with clear error messages

**Trade-off:** Weaker compile-time guarantees than a dedicated `CrossFieldRule` subclass. Accepted because the params are validated at runtime with descriptive exceptions.

## 7. MCP over Stdio (JSON-RPC 2.0)

**Decision:** MCP server communicates via stdin/stdout using JSON-RPC 2.0.

**Reasoning:**
- Standard MCP protocol — compatible with Kiro and other MCP clients
- No network dependencies — works locally without server lifecycle management
- Easy to test with piped streams (`PipedInputStream`/`PipedOutputStream`)
- Simple to configure as a Kiro MCP server

**Alternative considered:** HTTP-based REST server — adds complexity for server lifecycle, port management, and HTTP client dependencies.

## 8. Factory Pattern for Parsers and Rule Loaders

**Decision:** `DataParserFactory` and `RuleLoaderFactory` select implementations based on file extension or URI scheme.

**Reasoning:**
- Simple, predictable selection logic
- New formats require only adding a new parser and updating the factory
- No configuration files or complex registration

**Alternative considered:** Java Service Provider Interface (SPI) — more automatic discovery but overkill for 2-3 implementations.

## 9. Deterministic Finding Ordering

**Decision:** `ValidationFinding` implements `Comparable` with ordering: severity (descending) → record index → rule ID → field name.

**Reasoning:**
- Reports are reproducible and diffable across runs
- Most severe findings appear first for quick triage
- Deterministic ordering eliminates flaky test assertions

## 10. Separation of CLI and Business Logic

**Decision:** `PolicyDqApi` contains all orchestration logic. CLI commands are thin wrappers that call API methods and map results to exit codes.

**Reasoning:**
- API is independently testable without CLI framework
- API can be embedded in other applications
- CLI evolution doesn't affect business logic

## Intentionally Deferred

The following items were considered but intentionally deferred due to scope constraints:

- **Remote URL-based rule loading** — Would require HTTP client and error handling
- **Parallel validation for large datasets** — Would add concurrency complexity
- **Plugin-based validator discovery** — SPI-based loading would be over-engineered for current scope
- **Configuration file for defaults** — CLI flags are sufficient for current use cases
- **HTML report format** — JSON and Markdown cover most needs; HTML can be generated from Markdown
- **Property-based testing** — Would strengthen validation but requires jqwik dependency
- **Snapshot testing for Markdown** — Good practice but adds test maintenance burden
