package com.policydq.parsers;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import com.policydq.models.DataRecord;
import com.policydq.models.DataSet;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses CSV files into a DataSet.
 * Expects the first row to be a header row defining field names.
 */
public class CsvDataParser implements DataParser {

    @Override
    public DataSet parse(Path filePath) throws DataParseException {
        if (!Files.exists(filePath)) {
            throw new DataParseException("File not found: " + filePath);
        }

        try (Reader reader = Files.newBufferedReader(filePath);
             CSVReader csvReader = new CSVReader(reader)) {

            List<String[]> allRows = csvReader.readAll();
            if (allRows.isEmpty()) {
                throw new DataParseException("CSV file is empty: " + filePath);
            }

            String[] headers = allRows.get(0);
            List<DataRecord> records = new ArrayList<>();

            for (int i = 1; i < allRows.size(); i++) {
                String[] row = allRows.get(i);
                Map<String, String> fields = new LinkedHashMap<>();

                for (int j = 0; j < headers.length; j++) {
                    String value = (j < row.length) ? row[j] : null;
                    // Treat empty strings as null for consistency
                    if (value != null && value.isEmpty()) {
                        value = null;
                    }
                    fields.put(headers[j].trim(), value);
                }

                records.add(new DataRecord(i - 1, fields));
            }

            return new DataSet(filePath.getFileName().toString(), records);

        } catch (IOException e) {
            throw new DataParseException("Failed to read CSV file: " + filePath, e);
        } catch (CsvException e) {
            throw new DataParseException("Failed to parse CSV file: " + filePath, e);
        }
    }

    @Override
    public boolean supports(Path filePath) {
        String name = filePath.getFileName().toString().toLowerCase();
        return name.endsWith(".csv");
    }
}
