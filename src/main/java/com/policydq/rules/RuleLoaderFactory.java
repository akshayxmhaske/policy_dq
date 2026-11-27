package com.policydq.rules;

import java.util.List;

/**
 * Factory for selecting the appropriate RuleLoader based on the rules source.
 */
public final class RuleLoaderFactory {

    private static final List<RuleLoader> LOADERS = List.of(
            new com.policydq.mcp.McpRuleLoader(),
            new LocalRuleLoader()
    );

    private RuleLoaderFactory() {
        // utility class
    }

    /**
     * Get a rule loader that supports the given source.
     *
     * @param source The rules source string (file path or MCP URI).
     * @return An appropriate RuleLoader.
     * @throws RuleLoadException if no loader supports the source.
     */
    public static RuleLoader getLoader(String source) {
        return LOADERS.stream()
                .filter(loader -> loader.supports(source))
                .findFirst()
                .orElseThrow(() -> new RuleLoadException(
                        "No rule loader found for source: " + source));
    }
}
