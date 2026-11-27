package com.policydq.unit.parsers;

import com.policydq.models.DataRecord;
import com.policydq.models.DataSet;
import com.policydq.parsers.CsvDataParser;
import com.policydq.parsers.DataParseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvDataParserTest {

    private CsvDataParser parser;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        parser = new CsvDataParser();
    }

    @Test
    void testParseValidCsv() throws IOException {
        Path csvFile = tempDir.resolve("test.csv");
        Files.writeString(csvFile, "name,age,email\nAlice,30,alice@example.com\nBob,25,bob@example.com\n");

        DataSet dataSet = parser.parse(csvFile);
        assertThat(dataSet.size()).isEqualTo(2);
        assertThat(dataSet.getFieldNames()).containsExactly("name", "age", "email");

        DataRecord first = dataSet.getRecords().get(0);
        assertThat(first.getValue("name")).isEqualTo("Alice");
        assertThat(first.getValue("age")).isEqualTo("30");
        assertThat(first.getIndex()).isEqualTo(0);
    }

    @Test
    void testEmptyValues() throws IOException {
        Path csvFile = tempDir.resolve("empty.csv");
        Files.writeString(csvFile, "name,age\nAlice,\n,25\n");

        DataSet dataSet = parser.parse(csvFile);
        assertThat(dataSet.size()).isEqualTo(2);
        // Empty string values should become null
        assertThat(dataSet.getRecords().get(0).getValue("age")).isNull();
        assertThat(dataSet.getRecords().get(1).getValue("name")).isNull();
    }

    @Test
    void testFileNotFound() {
        Path missing = tempDir.resolve("nonexistent.csv");
        assertThatThrownBy(() -> parser.parse(missing))
                .isInstanceOf(DataParseException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void testEmptyFile() throws IOException {
        Path emptyFile = tempDir.resolve("empty.csv");
        Files.writeString(emptyFile, "");
        assertThatThrownBy(() -> parser.parse(emptyFile))
                .isInstanceOf(DataParseException.class);
    }

    @Test
    void testSupports() {
        assertThat(parser.supports(Path.of("data.csv"))).isTrue();
        assertThat(parser.supports(Path.of("data.CSV"))).isTrue();
        assertThat(parser.supports(Path.of("data.json"))).isFalse();
    }
}
