package com.policydq.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.policydq.models.Rule;
import com.policydq.models.RuleType;
import com.policydq.models.Severity;
import com.policydq.rules.RuleLoadException;
import com.policydq.rules.RuleLoader;

import java.io.*;
import java.util.*;

/**
 * MCP-backed rule loader that communicates with an MCP server via stdio (JSON-RPC 2.0).
 *
 * <p>Sources prefixed with {@code mcp://} are routed to this loader. The URI format is:
 * {@code mcp://<server-command>/<resource-name>}
 *
 * <p>Example: {@code mcp://java -jar mcp-server.jar/customer-rules}
 *
 * <p>This loader starts the MCP server process, sends a {@code resources/read} request,
 * and parses the returned rules.</p>
 */
public class McpRuleLoader implements RuleLoader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public List<Rule> loadRules(String source) throws RuleLoadException {
        if (!supports(source)) {
            throw new RuleLoadException("Source is not an MCP URI: " + source);
        }

        McpUri parsed = McpUri.parse(source);

        try {
            return fetchRulesFromMcp(parsed);
        } catch (RuleLoadException e) {
            throw e;
        } catch (Exception e) {
            throw new RuleLoadException("Failed to load rules from MCP: " + source, e);
        }
    }

    @Override
    public boolean supports(String source) {
        return source != null && source.startsWith("mcp://");
    }

    @SuppressWarnings("unchecked")
    private List<Rule> fetchRulesFromMcp(McpUri uri) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(uri.commandParts());
        pb.redirectErrorStream(false);
        Process process = pb.start();

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(process.getOutputStream()));
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(process.getInputStream()))) {

            // Send initialize request
            Map<String, Object> initRequest = createJsonRpcRequest("initialize", 1,
                    Map.of(
                            "protocolVersion", "2024-11-05",
                            "capabilities", Map.of(),
                            "clientInfo", Map.of("name", "policy-dq", "version", "1.0.0")
                    ));
            sendRequest(writer, initRequest);
            readResponse(reader); // Read init response

            // Send initialized notification
            Map<String, Object> initializedNotification = Map.of(
                    "jsonrpc", "2.0",
                    "method", "notifications/initialized"
            );
            sendRequest(writer, initializedNotification);

            // Send resources/read request
            Map<String, Object> readRequest = createJsonRpcRequest("resources/read", 2,
                    Map.of("uri", "policy-dq://rules/" + uri.resourceName()));
            sendRequest(writer, readRequest);
            Map<String, Object> response = readResponse(reader);

            // Parse the rules from the response
            Map<String, Object> result = (Map<String, Object>) response.get("result");
            if (result == null) {
                Map<String, Object> error = (Map<String, Object>) response.get("error");
                String msg = error != null ? error.get("message").toString() : "Unknown error";
                throw new RuleLoadException("MCP server error: " + msg);
            }

            List<Map<String, Object>> contents = (List<Map<String, Object>>) result.get("contents");
            if (contents == null || contents.isEmpty()) {
                throw new RuleLoadException("MCP server returned no contents");
            }

            String text = contents.get(0).get("text").toString();
            Map<String, Object> rulesData = MAPPER.readValue(text, Map.class);
            List<Map<String, Object>> rawRules = (List<Map<String, Object>>) rulesData.get("rules");

            return parseRules(rawRules);

        } finally {
            process.destroyForcibly();
        }
    }

    private Map<String, Object> createJsonRpcRequest(String method, int id,
                                                     Map<String, Object> params) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("jsonrpc", "2.0");
        request.put("id", id);
        request.put("method", method);
        request.put("params", params);
        return request;
    }

    private void sendRequest(BufferedWriter writer, Map<String, Object> request)
            throws IOException {
        String json = MAPPER.writeValueAsString(request);
        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readResponse(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        if (line == null) {
            throw new RuleLoadException("MCP server closed connection unexpectedly");
        }
        return MAPPER.readValue(line, Map.class);
    }

    @SuppressWarnings("unchecked")
    private List<Rule> parseRules(List<Map<String, Object>> rawRules) {
        List<Rule> rules = new ArrayList<>();
        for (Map<String, Object> raw : rawRules) {
            rules.add(new Rule(
                    raw.get("id").toString(),
                    (String) raw.get("field"),
                    RuleType.fromString(raw.get("type").toString()),
                    raw.containsKey("severity")
                            ? Severity.fromString(raw.get("severity").toString())
                            : Severity.ERROR,
                    (String) raw.get("message"),
                    (Map<String, Object>) raw.getOrDefault("params", Map.of())
            ));
        }
        return rules;
    }

    /**
     * Parsed MCP URI representation.
     */
    record McpUri(String command, String resourceName) {
        static McpUri parse(String uri) {
            // Format: mcp://<command>/<resource>
            String stripped = uri.substring("mcp://".length());
            int lastSlash = stripped.lastIndexOf('/');
            if (lastSlash <= 0) {
                throw new RuleLoadException("Invalid MCP URI format: " + uri
                        + ". Expected: mcp://<command>/<resource>");
            }
            String command = stripped.substring(0, lastSlash);
            String resource = stripped.substring(lastSlash + 1);
            return new McpUri(command, resource);
        }

        String[] commandParts() {
            return command.split("\\s+");
        }
    }
}
