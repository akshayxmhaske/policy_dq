package com.policydq.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Represents a single validation rule definition.
 *
 * <p>A rule specifies what to validate (field), how to validate it (type),
 * the severity of a violation, and optional parameters specific to the rule type.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Rule(
        @JsonProperty("id") String id,
        @JsonProperty("field") String field,
        @JsonProperty("type") RuleType type,
        @JsonProperty("severity") Severity severity,
        @JsonProperty("message") String message,
        @JsonProperty("params") Map<String, Object> params
) {
    /**
     * Compact constructor with defaults.
     */
    public Rule {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Rule id must not be null or blank");
        }
        if (type == null) {
            throw new IllegalArgumentException("Rule type must not be null for rule: " + id);
        }
        if (severity == null) {
            severity = Severity.ERROR;
        }
        if (message == null || message.isBlank()) {
            message = "Validation failed for rule: " + id;
        }
        if (params == null) {
            params = Map.of();
        }
    }

    /**
     * Retrieve a typed parameter value, or a default.
     */
    @SuppressWarnings("unchecked")
    public <T> T getParam(String key, T defaultValue) {
        Object value = params.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return (T) value;
        } catch (ClassCastException e) {
            return defaultValue;
        }
    }

    /**
     * Retrieve a required String parameter.
     */
    public String getRequiredStringParam(String key) {
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalArgumentException(
                    "Rule '" + id + "' is missing required parameter: " + key);
        }
        return value.toString();
    }
}
