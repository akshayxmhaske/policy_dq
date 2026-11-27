package com.policydq.reporters;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.policydq.models.ValidationReport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates a JSON validation report file.
 */
public class JsonReporter implements Reporter {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Override
    public Path generateReport(ValidationReport report, Path outputDir) throws ReportException {
        try {
            Files.createDirectories(outputDir);
            Path outputFile = outputDir.resolve("report.json");
            MAPPER.writeValue(outputFile.toFile(), report);
            return outputFile;
        } catch (IOException e) {
            throw new ReportException("Failed to write JSON report", e);
        }
    }

    @Override
    public String getFileExtension() {
        return ".json";
    }

    /**
     * Serialize a report to a JSON string (useful for API consumers).
     */
    public String toJsonString(ValidationReport report) {
        try {
            return MAPPER.writeValueAsString(report);
        } catch (IOException e) {
            throw new ReportException("Failed to serialize report to JSON", e);
        }
    }
}
