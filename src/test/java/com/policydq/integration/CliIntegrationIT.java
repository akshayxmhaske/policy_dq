package com.policydq.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.policydq.api.PolicyDqApi;
import com.policydq.mcp.McpServer;
import com.policydq.models.*;
import com.policydq.rules.LocalRuleLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CliIntegrationIT {

    private PolicyDqApi api;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        ByteArrayOutputStream devNull = new ByteArrayOutputStream();
        api = new PolicyDqApi(new PrintStream(devNull));
    }

    private Path writeValidCsv() throws IOException {
        Path csvFile = tempDir.resolve("valid.csv");
        Files.writeString(csvFile, """
                customer_id,name,email,age,start_date,end_date
                C001,Alice,alice@example.com,30,2024-01-01,2024-12-31
                C002,Bob,bob@example.com,45,2024-03-15,2024-09-30
                """);
        return csvFile;
    }

    private Path writeInvalidCsv() throws IOException {
        Path csvFile = tempDir.resolve("invalid.csv");
        Files.writeString(csvFile, """
                customer_id,name,email,age,start_date,end_date
                C001,Alice,alice@example.com,30,2024-01-01,2024-12-31
                ,,not-an-email,15,2024-03-15,2024-09-30
                C001,Carol,carol@example.com,abc,2024-02-01,2025-01-31
                """);
        return csvFile;
    }

    private Path writeRulesYaml() throws IOException {
        Path rulesFile = tempDir.resolve("rules.yaml");
        Files.writeString(rulesFile, """
                rules:
                  - id: "id_required"
                    field: "customer_id"
                    type: "required"
                    severity: "error"
                    message: "ID required"
                  - id: "name_required"
                    field: "name"
                    type: "required"
                    severity: "error"
                    message: "Name required"
                  - id: "email_format"
                    field: "email"
                    type: "regex"
                    severity: "error"
                    message: "Bad email"
                    params:
                      pattern: "^[\\\\w.+-]+@[\\\\w-]+\\\\.[\\\\w.]+$"
                  - id: "age_type"
                    field: "age"
                    type: "type_check"
                    severity: "error"
                    message: "Age must be integer"
                    params:
                      expected_type: "integer"
                  - id: "age_range"
                    field: "age"
                    type: "range"
                    severity: "warning"
                    message: "Age must be 18-99"
                    params:
                      min: 18
                      max: 99
                  - id: "id_unique"
                    field: "customer_id"
                    type: "uniqueness"
                    severity: "error"
                    message: "ID must be unique"
                  - id: "dates_check"
                    field: null
                    type: "cross_field"
                    severity: "error"
                    message: "End date must be >= start date"
                    params:
                      left_field: "end_date"
                      operator: ">="
                      right_field: "start_date"
                """);
        return rulesFile;
    }

    @Test
    void testValidCsvValidation() throws IOException {
        Path csv = writeValidCsv();
        Path rules = writeRulesYaml();
        Path outputDir = tempDir.resolve("output");

        ValidationReport report = api.validate(csv, rules.toString(), outputDir);

        assertThat(report.passesThreshold(Severity.ERROR)).isTrue();
        long errorFindings = report.findings().stream()
                .filter(f -> f.severity().meetsThreshold(Severity.ERROR))
                .count();
        assertThat(errorFindings).isEqualTo(0);
    }

    @Test
    void testInvalidCsvValidation() throws IOException {
        Path csv = writeInvalidCsv();
        Path rules = writeRulesYaml();
        Path outputDir = tempDir.resolve("output");

        ValidationReport report = api.validate(csv, rules.toString(), outputDir);

        assertThat(report.findings()).isNotEmpty();
        assertThat(report.passesThreshold(Severity.ERROR)).isFalse();
    }

    @Test
    void testJsonInputValidation() throws IOException {
        Path jsonFile = tempDir.resolve("valid.json");
        Files.writeString(jsonFile, """
                [
                  {"customer_id": "C001", "name": "Alice", "email": "alice@example.com", "age": "30", "start_date": "2024-01-01", "end_date": "2024-12-31"},
                  {"customer_id": "C002", "name": "Bob", "email": "bob@example.com", "age": "45", "start_date": "2024-03-15", "end_date": "2024-09-30"}
                ]
                """);
        Path rules = writeRulesYaml();

        ValidationReport report = api.validateOnly(jsonFile, rules.toString());
        assertThat(report.totalRecords()).isEqualTo(2);
    }

    @Test
    void testInvalidJsonValidation() throws IOException {
        Path jsonFile = tempDir.resolve("invalid.json");
        Files.writeString(jsonFile, """
                [
                  {"customer_id": null, "name": null, "email": "not-email", "age": "abc", "start_date": "2024-06-01", "end_date": "2024-01-30"}
                ]
                """);
        Path rules = writeRulesYaml();

        ValidationReport report = api.validateOnly(jsonFile, rules.toString());
        assertThat(report.findings()).isNotEmpty();
    }

    @Test
    void testJsonReportGeneration() throws Exception {
        Path csv = writeValidCsv();
        Path rules = writeRulesYaml();
        Path outputDir = tempDir.resolve("output");

        api.validate(csv, rules.toString(), outputDir);

        Path reportJson = outputDir.resolve("report.json");
        assertThat(reportJson).exists();

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        ValidationReport loaded = mapper.readValue(reportJson.toFile(), ValidationReport.class);
        assertThat(loaded.sourceFile()).isEqualTo("valid.csv");
        assertThat(loaded.summary()).isNotNull();
    }

    @Test
    void testMarkdownReportGeneration() throws Exception {
        Path csv = writeValidCsv();
        Path rules = writeRulesYaml();
        Path outputDir = tempDir.resolve("output");

        api.validate(csv, rules.toString(), outputDir);

        Path reportMd = outputDir.resolve("report.md");
        assertThat(reportMd).exists();

        String content = Files.readString(reportMd);
        assertThat(content).contains("# Policy DQ");
        assertThat(content).contains("## Overview");
    }

    @Test
    void testLocalRuleLoading() throws IOException {
        Path rules = writeRulesYaml();
        LocalRuleLoader loader = new LocalRuleLoader();
        List<Rule> loaded = loader.loadRules(rules.toString());

        assertThat(loaded).hasSize(7);
        assertThat(loaded.stream().map(Rule::id)).contains("id_required", "email_format", "age_range");
    }

    @Test
    void testSeverityThreshold() {
        // Create a report with only WARNING findings
        List<ValidationFinding> warningFindings = List.of(
                new ValidationFinding("warn1", "age", 0, Severity.WARNING,
                        "Age out of range", "10")
        );
        ValidationReport report = ValidationReport.build("test.csv", "rules.yaml",
                5, 2, warningFindings);

        assertThat(report.passesThreshold(Severity.ERROR)).isTrue();
        assertThat(report.passesThreshold(Severity.WARNING)).isFalse();
        assertThat(report.passesThreshold(Severity.INFO)).isFalse();
    }

    @Test
    @SuppressWarnings("unchecked")
    void testMcpRuleLoaderSimulated() throws Exception {
        // Set up piped streams to simulate MCP stdio communication
        PipedInputStream serverIn = new PipedInputStream();
        PipedOutputStream clientOut = new PipedOutputStream(serverIn);
        PipedInputStream clientIn = new PipedInputStream();
        PipedOutputStream serverOut = new PipedOutputStream(clientIn);

        McpServer server = new McpServer(serverIn, serverOut);
        Thread serverThread = new Thread(() -> {
            try {
                server.run();
            } catch (IOException e) {
                // Expected when streams close
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();

        try {
            ObjectMapper mapper = new ObjectMapper();
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(clientOut));
            BufferedReader reader = new BufferedReader(new InputStreamReader(clientIn));

            // Send initialize request
            Map<String, Object> initRequest = new LinkedHashMap<>();
            initRequest.put("jsonrpc", "2.0");
            initRequest.put("id", 1);
            initRequest.put("method", "initialize");
            initRequest.put("params", Map.of(
                    "protocolVersion", "2024-11-05",
                    "capabilities", Map.of(),
                    "clientInfo", Map.of("name", "test", "version", "1.0")
            ));
            writer.write(mapper.writeValueAsString(initRequest));
            writer.newLine();
            writer.flush();

            // Read initialize response
            String initResponse = reader.readLine();
            Map<String, Object> initResult = mapper.readValue(initResponse, Map.class);
            assertThat(initResult).containsKey("result");
            Map<String, Object> result = (Map<String, Object>) initResult.get("result");
            assertThat(result).containsKey("serverInfo");

            // Send resources/read request for customer rules
            Map<String, Object> readRequest = new LinkedHashMap<>();
            readRequest.put("jsonrpc", "2.0");
            readRequest.put("id", 2);
            readRequest.put("method", "resources/read");
            readRequest.put("params", Map.of("uri", "policy-dq://rules/customer"));
            writer.write(mapper.writeValueAsString(readRequest));
            writer.newLine();
            writer.flush();

            // Read resources/read response
            String readResponse = reader.readLine();
            Map<String, Object> readResult = mapper.readValue(readResponse, Map.class);
            assertThat(readResult).containsKey("result");

            Map<String, Object> resourceResult = (Map<String, Object>) readResult.get("result");
            List<Map<String, Object>> contents = (List<Map<String, Object>>) resourceResult.get("contents");
            assertThat(contents).isNotEmpty();

            String rulesText = contents.get(0).get("text").toString();
            Map<String, Object> rulesData = mapper.readValue(rulesText, Map.class);
            List<Map<String, Object>> rules = (List<Map<String, Object>>) rulesData.get("rules");
            assertThat(rules).isNotEmpty();
            assertThat(rules.get(0)).containsKey("id");
            assertThat(rules.get(0)).containsKey("type");

        } finally {
            clientOut.close();
            serverThread.interrupt();
        }
    }
}
