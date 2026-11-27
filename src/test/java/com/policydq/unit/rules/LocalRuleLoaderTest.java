package com.policydq.unit.rules;

import com.policydq.models.Rule;
import com.policydq.models.RuleType;
import com.policydq.models.Severity;
import com.policydq.rules.LocalRuleLoader;
import com.policydq.rules.RuleLoadException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalRuleLoaderTest {

    private LocalRuleLoader loader;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        loader = new LocalRuleLoader();
    }

    @Test
    void testLoadYamlRules() throws IOException {
        Path yamlFile = tempDir.resolve("rules.yaml");
        Files.writeString(yamlFile, """
                rules:
                  - id: "email_required"
                    field: "email"
                    type: "required"
                    severity: "error"
                    message: "Email is required"
                  - id: "age_range"
                    field: "age"
                    type: "range"
                    severity: "warning"
                    message: "Age out of range"
                    params:
                      min: 18
                      max: 99
                """);

        List<Rule> rules = loader.loadRules(yamlFile.toString());
        assertThat(rules).hasSize(2);
        assertThat(rules.get(0).id()).isEqualTo("email_required");
        assertThat(rules.get(0).type()).isEqualTo(RuleType.REQUIRED);
        assertThat(rules.get(0).severity()).isEqualTo(Severity.ERROR);
        assertThat(rules.get(1).id()).isEqualTo("age_range");
        assertThat(rules.get(1).type()).isEqualTo(RuleType.RANGE);
        assertThat(rules.get(1).params()).containsEntry("min", 18);
    }

    @Test
    void testLoadJsonRules() throws IOException {
        Path jsonFile = tempDir.resolve("rules.json");
        Files.writeString(jsonFile, """
                {
                  "rules": [
                    {
                      "id": "name_required",
                      "field": "name",
                      "type": "required",
                      "severity": "error",
                      "message": "Name is required"
                    }
                  ]
                }
                """);

        List<Rule> rules = loader.loadRules(jsonFile.toString());
        assertThat(rules).hasSize(1);
        assertThat(rules.get(0).id()).isEqualTo("name_required");
        assertThat(rules.get(0).field()).isEqualTo("name");
    }

    @Test
    void testMissingFile() {
        assertThatThrownBy(() -> loader.loadRules("/nonexistent/rules.yaml"))
                .isInstanceOf(RuleLoadException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void testMissingRulesKey() throws IOException {
        Path yamlFile = tempDir.resolve("bad.yaml");
        Files.writeString(yamlFile, "data:\n  - value: 1\n");

        assertThatThrownBy(() -> loader.loadRules(yamlFile.toString()))
                .isInstanceOf(RuleLoadException.class)
                .hasMessageContaining("rules");
    }

    @Test
    void testSupports() {
        assertThat(loader.supports("/path/to/rules.yaml")).isTrue();
        assertThat(loader.supports("/path/to/rules.json")).isTrue();
        assertThat(loader.supports("mcp://server/resource")).isFalse();
    }

    @Test
    void testRuleDefaults() throws IOException {
        Path yamlFile = tempDir.resolve("defaults.yaml");
        Files.writeString(yamlFile, """
                rules:
                  - id: "simple_rule"
                    field: "name"
                    type: "required"
                """);

        List<Rule> rules = loader.loadRules(yamlFile.toString());
        assertThat(rules).hasSize(1);
        // Default severity should be ERROR
        assertThat(rules.get(0).severity()).isEqualTo(Severity.ERROR);
        // Default message should contain rule ID
        assertThat(rules.get(0).message()).contains("simple_rule");
    }
}
