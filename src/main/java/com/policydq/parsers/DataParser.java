package com.policydq.parsers;

import com.policydq.models.DataSet;

import java.nio.file.Path;

/**
 * Interface for parsing structured data files into a DataSet.
 */
public interface DataParser {

    /**
     * Parse a data file into a DataSet.
     *
     * @param filePath Path to the input data file.
     * @return A DataSet containing the parsed records.
     * @throws DataParseException if the file cannot be parsed.
     */
    DataSet parse(Path filePath) throws DataParseException;

    /**
     * Check if this parser supports the given file format.
     *
     * @param filePath Path to the file.
     * @return true if this parser can handle the file.
     */
    boolean supports(Path filePath);
}
