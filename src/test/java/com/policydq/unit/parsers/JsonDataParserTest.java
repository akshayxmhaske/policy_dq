package com.policydq.unit.parsers;

import com.policydq.models.DataSet;
import com.policydq.parsers.DataParseException;
import com.policydq.parsers.JsonDataParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonDataParserTest {

    private JsonDataParser parser;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        parser = new JsonDataParser();
    }

    @Test
    void testParseValidJson() throws IOException {
        Path jsonFile = tempDir.resolve("test.json");
        Files.writeString(jsonFile, """
                [
                  {"name": "Alice", "age": 30, "email": "alice@example.com"},
                  {"name": "Bob", "age": 25, "email": "bob@example.com"}
                ]
                """);

        DataSet dataSet = parser.parse(jsonFile);
        assertThat(dataSet.size()).isEqualTo(2);
        assertThat(dataSet.getRecords().get(0).getValue("name")).isEqualTo("Alice");
        assertThat(dataSet.getRecords().get(1).getValue("age")).isEqualTo("25");
    }

    @Test
    void testNullValues() throws IOException {
        Path jsonFile = tempDir.resolve("nulls.json");
        Files.writeString(jsonFile, """
                [{"name": null, "age": 30}]
                """);

        DataSet dataSet = parser.parse(jsonFile);
        assertThat(dataSet.getRecords().get(0).getValue("name")).isNull();
        assertThat(dataSet.getRecords().get(0).getValue("age")).isEqualTo("30");
    }

    @Test
    void testNumericConversion() throws IOException {
        Path jsonFile = tempDir.resolve("nums.json");
        Files.writeString(jsonFile, """
                [{"price": 19.99, "qty": 5, "active": true}]
                """);

        DataSet dataSet = parser.parse(jsonFile);
        assertThat(dataSet.getRecords().get(0).getValue("price")).isEqualTo("19.99");
        assertThat(dataSet.getRecords().get(0).getValue("qty")).isEqualTo("5");
        assertThat(dataSet.getRecords().get(0).getValue("active")).isEqualTo("true");
    }

    @Test
    void testFileNotFound() {
        Path missing = tempDir.resolve("nonexistent.json");
        assertThatThrownBy(() -> parser.parse(missing))
                .isInstanceOf(DataParseException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void testSupports() {
        assertThat(parser.supports(Path.of("data.json"))).isTrue();
        assertThat(parser.supports(Path.of("data.JSON"))).isTrue();
        assertThat(parser.supports(Path.of("data.csv"))).isFalse();
    }
}
