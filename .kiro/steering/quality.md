# Quality Standards — Policy DQ

## Code Quality

### Documentation
- All public classes must have a Javadoc class-level comment explaining purpose
- All public methods must have Javadoc with `@param` and `@return` where applicable
- Complex algorithms or non-obvious logic must have inline comments

### Immutability
- Use Java `record` types for all data-carrying classes
- Collections returned from public APIs must be unmodifiable
- Favor `List.of()`, `Map.of()`, `Collections.unmodifiable*()` over mutable collections

### Interfaces & Extensibility
- Every extension point has an interface: `DataParser`, `FieldValidator`, `Reporter`, `RuleLoader`
- Factory classes select implementations at runtime
- New implementations require no changes to existing code (Open-Closed Principle)

### Error Handling
- Each module defines its own exception: `DataParseException`, `RuleLoadException`, `ReportException`
- Exceptions carry meaningful messages including the source of the problem
- Never swallow exceptions; re-throw with context or log and handle
- Illegal arguments throw `IllegalArgumentException` with descriptive messages

## Validation Quality

### Determinism
- Findings are sorted by: severity (descending) → record index → rule ID → field name
- Same input + same rules = identical report (except timestamp)
- No random ordering, no hash-dependent iteration in output

### Null Safety
- Validators skip null/blank values for type checks, regex, and range (let RequiredFieldValidator handle presence)
- Cross-field validator skips comparison when either field is missing
- Uniqueness validator ignores null values in duplicate detection

### Edge Cases
- Empty datasets produce a valid report with zero findings
- Empty rules list produces a report with zero findings
- Rules with missing optional fields use sensible defaults (severity → ERROR)

## Testing Quality

### Coverage Expectations
- Every validator type has dedicated unit tests for pass and fail cases
- Every parser has tests for valid input, edge cases, and error conditions
- Reporter tests verify both file generation and content structure
- Integration tests cover the full validate → report flow

### Test Properties
- **Deterministic**: No random data, no timing dependencies
- **Isolated**: Each test creates its own temp files via `@TempDir`
- **Readable**: Test methods named `test<Scenario>`, clear arrange-act-assert structure
- **Fast**: Unit tests complete in seconds; integration tests under 30 seconds total

### Assertion Style
- Use AssertJ for fluent, readable assertions
- Prefer specific assertions (`hasSize(1)`, `containsExactly(...)`) over generic ones
- Assert both positive (expected findings) and negative (no unexpected findings) cases

## Report Quality

### JSON Reports
- Serialized with Jackson, pretty-printed with 2-space indent
- Timestamps in ISO 8601 format (not epoch millis)
- All fields use snake_case naming for consistency

### Markdown Reports
- Well-structured with clear headings (H1 for title, H2 for sections)
- Summary and overview in table format
- Findings include severity badges (emoji-based)
- Escaped special characters to prevent Markdown rendering issues
