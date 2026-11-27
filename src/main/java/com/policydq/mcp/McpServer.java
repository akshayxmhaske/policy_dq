package com.policydq.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.util.*;

/**
 * A minimal MCP (Model Context Protocol) server that serves validation rule templates.
 *
 * <p>This server communicates over stdio using JSON-RPC 2.0 and exposes validation
 * rules as MCP resources. It can be used as a standalone process or integrated
 * into a Kiro MCP configuration.</p>
 *
 * <h3>Supported MCP capabilities:</h3>
 * <ul>
 *   <li>Resources: {@code policy-dq://rules/<template-name>}</li>
 *   <li>Tools: {@code generate_rules} — generates rule templates for a given domain</li>
 * </ul>
 *
 * <h3>Usage:</h3>
 * <pre>
 * java -cp policy-dq.jar com.policydq.mcp.McpServer
 * </pre>
 */
public class McpServer {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final Map<String, String> ruleTemplates;

    public McpServer(InputStream in, OutputStream out) {
        this.reader = new BufferedReader(new InputStreamReader(in));
        this.writer = new BufferedWriter(new OutputStreamWriter(out));
        this.ruleTemplates = loadBuiltInTemplates();
    }

    /**
     * Main entry point for the MCP server.
     */
    public static void main(String[] args) throws Exception {
        McpServer server = new McpServer(System.in, System.out);
        server.run();
    }

    /**
     * Run the MCP server event loop.
     */
    public void run() throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) continue;
            handleMessage(line);
        }
    }

    @SuppressWarnings("unchecked")
    private void handleMessage(String json) throws IOException {
        Map<String, Object> message = MAPPER.readValue(json, Map.class);
        String method = (String) message.get("method");
        Object id = message.get("id");

        if (method == null) return; // Ignore notifications without method

        switch (method) {
            case "initialize" -> handleInitialize(id);
            case "notifications/initialized" -> { /* no-op */ }
            case "resources/list" -> handleResourcesList(id);
            case "resources/read" -> handleResourcesRead(id, message);
            case "tools/list" -> handleToolsList(id);
            case "tools/call" -> handleToolsCall(id, message);
            default -> sendError(id, -32601, "Method not found: " + method);
        }
    }

    private void handleInitialize(Object id) throws IOException {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("protocolVersion", "2024-11-05");
        result.put("capabilities", Map.of(
                "resources", Map.of(),
                "tools", Map.of()
        ));
        result.put("serverInfo", Map.of(
                "name", "policy-dq-mcp-server",
                "version", "1.0.0"
        ));
        sendResult(id, result);
    }

    private void handleResourcesList(Object id) throws IOException {
        List<Map<String, Object>> resources = new ArrayList<>();
        for (String templateName : ruleTemplates.keySet()) {
            resources.add(Map.of(
                    "uri", "policy-dq://rules/" + templateName,
                    "name", templateName + " rules",
                    "description", "Validation rules for " + templateName + " data",
                    "mimeType", "application/json"
            ));
        }
        sendResult(id, Map.of("resources", resources));
    }

    @SuppressWarnings("unchecked")
    private void handleResourcesRead(Object id, Map<String, Object> message) throws IOException {
        Map<String, Object> params = (Map<String, Object>) message.get("params");
        String uri = (String) params.get("uri");

        // Extract template name from URI: policy-dq://rules/<name>
        String prefix = "policy-dq://rules/";
        if (!uri.startsWith(prefix)) {
            sendError(id, -32602, "Invalid resource URI: " + uri);
            return;
        }
        String templateName = uri.substring(prefix.length());
        String template = ruleTemplates.get(templateName);

        if (template == null) {
            sendError(id, -32602, "Unknown rule template: " + templateName);
            return;
        }

        sendResult(id, Map.of("contents", List.of(Map.of(
                "uri", uri,
                "mimeType", "application/json",
                "text", template
        ))));
    }

    private void handleToolsList(Object id) throws IOException {
        List<Map<String, Object>> tools = List.of(
                Map.of(
                        "name", "generate_rules",
                        "description", "Generate validation rule templates for a given domain",
                        "inputSchema", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "domain", Map.of(
                                                "type", "string",
                                                "description", "Domain to generate rules for (e.g., 'customer', 'order', 'employee')"
                                        ),
                                        "strictness", Map.of(
                                                "type", "string",
                                                "enum", List.of("low", "medium", "high"),
                                                "description", "How strict the rules should be",
                                                "default", "medium"
                                        )
                                ),
                                "required", List.of("domain")
                        )
                )
        );
        sendResult(id, Map.of("tools", tools));
    }

    @SuppressWarnings("unchecked")
    private void handleToolsCall(Object id, Map<String, Object> message) throws IOException {
        Map<String, Object> params = (Map<String, Object>) message.get("params");
        String toolName = (String) params.get("name");
        Map<String, Object> arguments = (Map<String, Object>) params.getOrDefault("arguments", Map.of());

        if ("generate_rules".equals(toolName)) {
            String domain = (String) arguments.getOrDefault("domain", "generic");
            String strictness = (String) arguments.getOrDefault("strictness", "medium");
            String rules = generateRulesForDomain(domain, strictness);

            sendResult(id, Map.of("content", List.of(Map.of(
                    "type", "text",
                    "text", rules
            ))));
        } else {
            sendError(id, -32602, "Unknown tool: " + toolName);
        }
    }

    private void sendResult(Object id, Map<String, Object> result) throws IOException {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", result);
        String json = MAPPER.writeValueAsString(response);
        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    private void sendError(Object id, int code, String message) throws IOException {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("error", Map.of("code", code, "message", message));
        String json = MAPPER.writeValueAsString(response);
        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    private Map<String, String> loadBuiltInTemplates() {
        Map<String, String> templates = new LinkedHashMap<>();

        templates.put("customer", """
                {
                  "rules": [
                    {
                      "id": "mcp_customer_id_required",
                      "field": "customer_id",
                      "type": "required",
                      "severity": "error",
                      "message": "Customer ID is required"
                    },
                    {
                      "id": "mcp_customer_id_unique",
                      "field": "customer_id",
                      "type": "uniqueness",
                      "severity": "error",
                      "message": "Customer ID must be unique"
                    },
                    {
                      "id": "mcp_email_required",
                      "field": "email",
                      "type": "required",
                      "severity": "error",
                      "message": "Email is required"
                    },
                    {
                      "id": "mcp_email_format",
                      "field": "email",
                      "type": "regex",
                      "severity": "error",
                      "message": "Email must be a valid email address",
                      "params": {
                        "pattern": "^[\\\\w.+-]+@[\\\\w-]+\\\\.[\\\\w.]+$"
                      }
                    },
                    {
                      "id": "mcp_age_range",
                      "field": "age",
                      "type": "range",
                      "severity": "warning",
                      "message": "Age must be between 18 and 99",
                      "params": {
                        "min": 18,
                        "max": 99
                      }
                    },
                    {
                      "id": "mcp_age_type",
                      "field": "age",
                      "type": "type_check",
                      "severity": "error",
                      "message": "Age must be an integer",
                      "params": {
                        "expected_type": "integer"
                      }
                    }
                  ]
                }
                """);

        templates.put("order", """
                {
                  "rules": [
                    {
                      "id": "mcp_order_id_required",
                      "field": "order_id",
                      "type": "required",
                      "severity": "error",
                      "message": "Order ID is required"
                    },
                    {
                      "id": "mcp_order_id_unique",
                      "field": "order_id",
                      "type": "uniqueness",
                      "severity": "error",
                      "message": "Order ID must be unique"
                    },
                    {
                      "id": "mcp_amount_type",
                      "field": "amount",
                      "type": "type_check",
                      "severity": "error",
                      "message": "Amount must be numeric",
                      "params": {
                        "expected_type": "decimal"
                      }
                    },
                    {
                      "id": "mcp_amount_range",
                      "field": "amount",
                      "type": "range",
                      "severity": "warning",
                      "message": "Amount must be positive",
                      "params": {
                        "min": 0.01
                      }
                    },
                    {
                      "id": "mcp_dates_valid",
                      "field": null,
                      "type": "cross_field",
                      "severity": "error",
                      "message": "Ship date must be on or after order date",
                      "params": {
                        "left_field": "ship_date",
                        "operator": ">=",
                        "right_field": "order_date"
                      }
                    }
                  ]
                }
                """);

        return templates;
    }

    private String generateRulesForDomain(String domain, String strictness) {
        // Retrieve the template if it exists, otherwise generate a basic one
        String template = ruleTemplates.get(domain.toLowerCase());
        if (template != null) {
            return template;
        }

        // Generate a basic template for unknown domains
        String defaultSeverity = switch (strictness) {
            case "high" -> "error";
            case "low" -> "warning";
            default -> "error";
        };

        return String.format("""
                {
                  "rules": [
                    {
                      "id": "mcp_%s_id_required",
                      "field": "%s_id",
                      "type": "required",
                      "severity": "%s",
                      "message": "%s ID is required"
                    },
                    {
                      "id": "mcp_%s_id_unique",
                      "field": "%s_id",
                      "type": "uniqueness",
                      "severity": "%s",
                      "message": "%s ID must be unique"
                    }
                  ]
                }
                """, domain, domain, defaultSeverity,
                capitalize(domain), domain, domain,
                defaultSeverity, capitalize(domain));
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
