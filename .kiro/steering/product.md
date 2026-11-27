# Product Context — Policy DQ

## Product Purpose

Policy DQ is a **policy-driven data quality validator** for structured data files. It validates CSV and JSON datasets against configurable business and data-quality rules, generates detailed reports, and provides actionable exit codes for CI/CD pipeline integration.

## Target User

- **Data Engineers** validating data pipelines before loading into warehouses
- **QA Analysts** checking data exports for correctness and completeness
- **CI/CD Pipelines** enforcing data quality gates as automated checks
- **Platform Teams** standardizing validation rules across data products

## Primary Use Case

A data engineer receives a CSV export from a partner system. Before ingesting it into the data warehouse, they run `policy-dq validate` with a rules file that encodes business constraints (required fields, format checks, range limits, uniqueness). The CLI produces a console summary, writes JSON and Markdown reports for review, and exits with a non-zero code if critical violations are found — blocking the pipeline.

## Success Criteria

1. All six validation rule types work correctly and are tested
2. CSV and JSON input files are parsed reliably
3. Rules load from local YAML/JSON files and from MCP-backed sources
4. Reports are generated in Console, JSON, and Markdown formats
5. CLI returns correct exit codes based on configurable severity thresholds
6. Java API is clean, documented, and usable independently of CLI
7. Findings are deterministically ordered across runs
8. All unit and integration tests pass
