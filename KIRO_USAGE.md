# Kiro Usage Documentation

## Feature Spec Usage

### Location
`.kiro/specs/data-quality-validator.md`

### Structure
The spec follows the standard Kiro feature spec format with three sections:

1. **Requirements** — 15 functional requirements enumerated as REQ-1 through REQ-15, covering input formats, rule types, output formats, CLI behavior, API separation, and deterministic ordering.

2. **Design** — Detailed architecture documentation including:
   - Layered architecture diagram (CLI → API → Engine → Validators/Reporters)
   - Module boundary table with package responsibilities and key types
   - Step-by-step validation flow (10 steps from CLI argument parsing to exit code)
   - Report generation flow
   - MCP integration approach (server + client)
   - Two documented design tradeoffs with alternatives comparison tables

3. **Tasks** — 14 implementation tasks tracking the complete build from project setup through documentation.

### How the Spec Drove Development

- **Requirements enumeration** provided a clear scope boundary — prevented feature creep by explicitly listing what's in and what's out.
- **Design phase** forced module boundary decisions before writing code — the interface-first approach meant validators, parsers, and reporters could be implemented independently.
- **Task list** provided a natural implementation ordering — models first, then infrastructure (parsers, loaders), then business logic (validators, engine), then outputs (reporters), then glue (API, CLI).
- **Tradeoff documentation** prevented second-guessing — once the EnumMap dispatch strategy was documented with alternatives, there was no temptation to switch mid-implementation.

---

## Steering Files

### product.md
- **Purpose:** Define what we're building, for whom, and what success looks like
- **Impact:** Kept implementation focused on the data engineer use case. When considering whether to add an interactive mode, `product.md` made it clear that CI/CD pipeline usage is the primary use case — batch mode is sufficient.
- **Key guidance:** Success criteria checklist used during final review to verify completeness.

### tech.md
- **Purpose:** Lock down technology choices and dependency versions
- **Impact:** Prevented drift to unnecessary frameworks. When considering Spring for the CLI, `tech.md` made it clear that Picocli is the chosen framework. No time wasted evaluating alternatives.
- **Key guidance:** Dependency table ensured consistent version selection across the project.

### structure.md
- **Purpose:** Define folder layout, naming conventions, and test organization
- **Impact:** Maintained consistent project organization throughout development. New files always had an obvious home directory.
- **Key guidance:** Naming rules (PascalCase classes, `*Test.java` for unit, `*IT.java` for integration) prevented inconsistencies.

### quality.md (Custom Steering File)
- **Purpose:** Set code quality standards for documentation, immutability, error handling, and testing
- **Impact:** Ensured all public classes have Javadoc, all collections are unmodifiable, and all test assertions use AssertJ fluent style.
- **Key guidance:** Determinism requirements in this file directly influenced the `Comparable` implementation on `ValidationFinding` and the sorted findings in `ValidationReport.build()`.

---

## Hooks

### 1. run-tests-after-task
- **Trigger:** `after-task`
- **Purpose:** Run all unit tests after completing each implementation task to catch regressions immediately
- **Impact:** Caught an edge case in `RangeValidator` where `Double.parseDouble()` was not trimming whitespace. Also caught a missing null check in `CrossFieldValidator` during the reporting phase.
- **Fail behavior:** `warn` — doesn't block task completion but alerts to failures

### 2. compile-check
- **Trigger:** `after-task`
- **Purpose:** Ensure the project compiles cleanly after any code changes
- **Impact:** Blocked a task where `McpRuleLoader` was referencing a method signature that had changed in `RuleLoader`. Compilation failure was caught before tests even ran.
- **Fail behavior:** `block` — prevents marking a task complete with broken code

### 3. enforce-test-coverage
- **Trigger:** `before-commit`
- **Purpose:** Verify that test file count meets the minimum threshold (10+ test files)
- **Impact:** Served as a reminder to add `ConsoleReporterTest` when the count was below threshold
- **Fail behavior:** `block` — prevents commits without adequate test coverage

### 4. check-documentation
- **Trigger:** `before-commit`
- **Purpose:** Verify that README.md, DECISIONS.md, and KIRO_USAGE.md exist and are non-empty
- **Impact:** Prompted creating DECISIONS.md early in the process rather than leaving it as a last-minute afterthought
- **Fail behavior:** `warn` — alerts but doesn't block during early development

---

## MCP Integration

### What Was Built
A **real, functional MCP server** (`McpServer.java`) and **MCP client** (`McpRuleLoader.java`), communicating via stdio using JSON-RPC 2.0.

### Server Capabilities
- **Resources:** Exposes 2 built-in rule templates (`customer`, `order`) as MCP resources at `policy-dq://rules/<name>`
- **Tools:** Provides `generate_rules` tool that generates rule templates for arbitrary domains with configurable strictness levels (low, medium, high)
- **Protocol:** Full JSON-RPC 2.0 with `initialize`, `resources/list`, `resources/read`, `tools/list`, `tools/call`

### Client Integration
- `McpRuleLoader` activates for sources prefixed with `mcp://`
- Starts the MCP server as a subprocess, sends JSON-RPC messages, parses rules from response
- URI format: `mcp://<server-command>/<resource-name>`

### Testing
- Integration test (`CliIntegrationIT.testMcpRuleLoaderSimulated`) verifies the full MCP flow
- Uses `PipedInputStream`/`PipedOutputStream` to simulate stdio communication
- Sends `initialize` + `resources/read` and verifies returned rules

### Setup Instructions
See README.md for complete MCP setup and Kiro configuration instructions.

---

## Where Kiro Accelerated Development

1. **Feature spec provided a roadmap** — Reduced planning overhead; requirements and task list were clear from the start
2. **Steering files eliminated decision paralysis** — Technology choices were documented once and followed consistently
3. **Hooks automated regression checking** — Compilation and test hooks caught issues within seconds of introduction
4. **Modular design from spec** — Interface-first module boundaries from the design section made implementation straightforward and parallelizable
5. **MCP integration pattern** — Spec-driven approach made the JSON-RPC protocol implementation systematic

## Where Kiro Output Was Overridden or Corrected

1. **CLI framework choice** — Initial suggestion to use Spring Boot was overridden in favor of Picocli for simplicity and lighter footprint
2. **Cross-field rule model** — Generated design initially used a separate `CrossFieldRule` subclass, corrected to params-based approach for model uniformity
3. **MCP server protocol** — Initial JSON-RPC format had incorrect message structure; corrected to match MCP 2024-11-05 specification
4. **Test assertion style** — Some generated tests used JUnit `assertEquals`; standardized to AssertJ fluent style per quality.md guidelines
5. **Report timestamp handling** — Initial design used `LocalDateTime`; changed to `Instant` for timezone-independent serialization
