package com.policydq.parsers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.policydq.models.DataRecord;
import com.policydq.models.DataSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses JSON files into a DataSet.
 * Expects the JSON to be an array of objects, where each object represents a record.
 */
public class JsonDataParser implements DataParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public DataSet parse(Path filePath) throws DataParseException {
        if (!Files.exists(filePath)) {
            throw new DataParseException("File not found: " + filePath);
        }

        try {
            List<Map<String, Object>> rawRecords = MAPPER.readValue(
                    Files.newInputStream(filePath),
                    new TypeReference<>() {}
            );

            List<DataRecord> records = new ArrayList<>();
            for (int i = 0; i < rawRecords.size(); i++) {
                Map<String, Object> raw = rawRecords.get(i);
                Map<String, String> fields = new LinkedHashMap<>();

                for (Map.Entry<String, Object> entry : raw.entrySet()) {
                    Object val = entry.getValue();
                    // Convert to string representation; null stays null
                    fields.put(entry.getKey(), val != null ? val.toString() : null);
                }

                records.add(new DataRecord(i, fields));
            }

            return new DataSet(filePath.getFileName().toString(), records);

        } catch (IOException e) {
            throw new DataParseException("Failed to parse JSON file: " + filePath, e);
        }
    }

    @Override
    public boolean supports(Path filePath) {
        String name = filePath.getFileName().toString().toLowerCase();
        return name.endsWith(".json");
    }
}
