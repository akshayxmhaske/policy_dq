package com.policydq.reporters;

import com.policydq.models.ValidationReport;

import java.nio.file.Path;

/**
 * Interface for generating validation reports in various formats.
 */
public interface Reporter {

    /**
     * Generate a report and write it to the specified output path.
     *
     * @param report    The validation report to render.
     * @param outputDir The directory to write the report to.
     * @return The path to the generated report file.
     * @throws ReportException if report generation fails.
     */
    Path generateReport(ValidationReport report, Path outputDir) throws ReportException;

    /**
     * Get the file extension for this reporter's output format.
     */
    String getFileExtension();
}
