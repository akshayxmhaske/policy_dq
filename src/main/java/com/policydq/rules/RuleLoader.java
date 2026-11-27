package com.policydq.rules;

import com.policydq.models.Rule;

import java.nio.file.Path;
import java.util.List;

/**
 * Interface for loading validation rules from various sources.
 */
public interface RuleLoader {

    /**
     * Load rules from a source (file path, URL, MCP resource, etc.).
     *
     * @param source The source identifier (file path or MCP URI).
     * @return A list of parsed rules.
     * @throws RuleLoadException if the rules cannot be loaded.
     */
    List<Rule> loadRules(String source) throws RuleLoadException;

    /**
     * Check if this loader can handle the given source.
     */
    boolean supports(String source);
}
