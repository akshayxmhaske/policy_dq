package com.policydq.models;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents a parsed dataset containing multiple records.
 */
public final class DataSet {
    private final String sourceName;
    private final List<DataRecord> records;
    private final Set<String> fieldNames;

    public DataSet(String sourceName, List<DataRecord> records) {
        this.sourceName = sourceName;
        this.records = Collections.unmodifiableList(records);
        this.fieldNames = records.isEmpty()
                ? Set.of()
                : Collections.unmodifiableSet(
                        new LinkedHashSet<>(
                                records.stream()
                                        .flatMap(r -> r.getFieldNames().stream())
                                        .toList()));
    }

    public String getSourceName() {
        return sourceName;
    }

    public List<DataRecord> getRecords() {
        return records;
    }

    public int size() {
        return records.size();
    }

    public Set<String> getFieldNames() {
        return fieldNames;
    }

    @Override
    public String toString() {
        return "DataSet[source=" + sourceName + ", records=" + records.size()
                + ", fields=" + fieldNames + "]";
    }
}
