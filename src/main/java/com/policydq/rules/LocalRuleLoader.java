package com.policydq.rules;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.policydq.models.Rule;
import com.policydq.models.RuleType;
import com.policydq.models.Severity;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads validation rules from local YAML or JSON files.
 *
 * <p>Expected YAML/JSON structure:
 * <pre>
 * rules:
 *   - id: "rule_1"
 *     field: "email"
 *     type: "regex"
 *     severity: "error"
 *     message: "Invalid email"
 *     params:
 *       pattern: "^[\\w.+-]+@[\\w-]+\\.[\\w.]+$"
 * </pre>
 */
public class LocalRuleLoader implements RuleLoader {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
    private static final Yaml YAML = new Yaml();

    @Override
    public List<Rule> loadRules(String source) throws RuleLoadException {
        Path path = Path.of(source);

        if (!Files.exists(path)) {
            throw new RuleLoadException("Rules file not found: " + source);
        }

        String fileName = path.getFileName().toString().toLowerCase();

        try {
            if (fileName.endsWith(".yaml") || fileName.endsWith(".yml")) {
                return loadYaml(path);
            } else if (fileName.endsWith(".json")) {
                return loadJson(path);
            } else {
                throw new RuleLoadException(
                        "Unsupported rules file format: " + fileName
                                + ". Supported: .yaml, .yml, .json");
            }
        } catch (IOException e) {
            throw new RuleLoadException("Failed to read rules file: " + source, e);
        }
    }

    @Override
    public boolean supports(String source) {
        // Supports anything that looks like a file path (not an MCP URI)
        return !source.startsWith("mcp://");
    }

    @SuppressWarnings("unchecked")
    private List<Rule> loadYaml(Path path) throws IOException {
        try (InputStream is = Files.newInputStream(path)) {
            Map<String, Object> data = YAML.load(is);
            if (data == null || !data.containsKey("rules")) {
                throw new RuleLoadException("YAML file must contain a 'rules' key: " + path);
            }

            List<Map<String, Object>> rawRules = (List<Map<String, Object>>) data.get("rules");
            return parseRuleMaps(rawRules);
        }
    }

    private List<Rule> loadJson(Path path) throws IOException {
        try (InputStream is = Files.newInputStream(path)) {
            Map<String, Object> data = JSON_MAPPER.readValue(is, new TypeReference<>() {});
            if (!data.containsKey("rules")) {
                throw new RuleLoadException("JSON file must contain a 'rules' key: " + path);
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rawRules = (List<Map<String, Object>>) data.get("rules");
            return parseRuleMaps(rawRules);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Rule> parseRuleMaps(List<Map<String, Object>> rawRules) {
        List<Rule> rules = new ArrayList<>();

        for (Map<String, Object> raw : rawRules) {
            String id = getRequiredString(raw, "id");
            String field = (String) raw.get("field");
            RuleType type = RuleType.fromString(getRequiredString(raw, "type"));
            Severity severity = raw.containsKey("severity")
                    ? Severity.fromString(raw.get("severity").toString())
                    : Severity.ERROR;
            String message = (String) raw.get("message");
            Map<String, Object> params = (Map<String, Object>) raw.getOrDefault("params", Map.of());

            rules.add(new Rule(id, field, type, severity, message, params));
        }

        return rules;
    }

    private String getRequiredString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            throw new RuleLoadException("Rule is missing required field: " + key);
        }
        return value.toString();
    }
}
