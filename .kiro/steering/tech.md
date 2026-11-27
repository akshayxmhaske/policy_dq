# Technology Context — Policy DQ

## Language & Runtime

- **Java 17** (LTS) — chosen for records, sealed classes, switch expressions, text blocks, and pattern matching
- Target compatibility: Java 17+; tested against Java 17 and Java 21

## Build & Packaging

- **Maven 3.8+** for build, dependency management, and packaging
- `maven-shade-plugin` produces a fat JAR with all dependencies for standalone CLI usage
- `maven-surefire-plugin` for unit tests, `maven-failsafe-plugin` for integration tests

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| Picocli | 4.7.x | CLI framework — annotation-driven commands, help generation |
| Jackson Databind | 2.17.x | JSON parsing and serialization |
| Jackson JSR310 | 2.17.x | Java Time (Instant) serialization support |
| SnakeYAML | 2.x | YAML rule file parsing |
| OpenCSV | 5.x | CSV file parsing with header support |
| JUnit Jupiter | 5.11.x | Unit and integration testing |
| Mockito | 5.x | Test mocking |
| AssertJ | 3.x | Fluent test assertions |

## Linting & Formatting

- Java compiler warnings treated as informational (not blocking)
- Consistent formatting enforced via IDE settings (4-space indent, 120-char line width)
- No Checkstyle or SpotBugs configured (scope constraint) — recommended for production

## Testing Tools

- **JUnit 5** (`@Test`, `@BeforeEach`, `@TempDir`, parameterized tests)
- **AssertJ** for fluent, readable assertions
- **Mockito** for mocking external dependencies in unit tests
- Unit tests: `src/test/java/**/unit/**/*Test.java`
- Integration tests: `src/test/java/**/integration/**/*IT.java`

## Typing Expectations

- Java is statically typed; no additional annotation processors beyond Picocli codegen
- Use `record` types for immutable data classes (Rule, ValidationFinding, ValidationReport)
- Use `enum` types for fixed value sets (Severity, RuleType)
- Use interfaces for extension points (DataParser, FieldValidator, Reporter, RuleLoader)
- **No Lombok** — Java records provide the same benefits without the dependency
