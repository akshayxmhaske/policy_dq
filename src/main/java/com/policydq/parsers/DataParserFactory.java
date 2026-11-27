package com.policydq.parsers;

import java.nio.file.Path;
import java.util.List;

/**
 * Factory that selects the appropriate DataParser for a given file.
 */
public final class DataParserFactory {

    private static final List<DataParser> PARSERS = List.of(
            new CsvDataParser(),
            new JsonDataParser()
    );

    private DataParserFactory() {
        // utility class
    }

    /**
     * Get a parser that supports the given file.
     *
     * @param filePath Path to the data file.
     * @return A DataParser for the file format.
     * @throws DataParseException if no parser supports the format.
     */
    public static DataParser getParser(Path filePath) {
        return PARSERS.stream()
                .filter(p -> p.supports(filePath))
                .findFirst()
                .orElseThrow(() -> new DataParseException(
                        "Unsupported file format: " + filePath.getFileName()
                                + ". Supported formats: CSV, JSON"));
    }
}
