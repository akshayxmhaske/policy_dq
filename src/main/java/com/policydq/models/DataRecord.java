package com.policydq.models;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Represents a single data record (row) in a dataset.
 * Preserves field order and provides typed access to values.
 */
public final class DataRecord {
    private final int index;
    private final Map<String, String> fields;

    public DataRecord(int index, Map<String, String> fields) {
        this.index = index;
        this.fields = new LinkedHashMap<>(fields);
    }

    public int getIndex() {
        return index;
    }

    /**
     * Get the raw string value of a field, or null if the field is absent.
     */
    public String getValue(String fieldName) {
        return fields.get(fieldName);
    }

    /**
     * Check if a field exists in this record (even if its value is null/empty).
     */
    public boolean hasField(String fieldName) {
        return fields.containsKey(fieldName);
    }

    /**
     * Get the set of all field names in this record.
     */
    public Set<String> getFieldNames() {
        return Collections.unmodifiableSet(fields.keySet());
    }

    /**
     * Get all fields as an unmodifiable map.
     */
    public Map<String, String> getAllFields() {
        return Collections.unmodifiableMap(fields);
    }

    @Override
    public String toString() {
        return "DataRecord[index=" + index + ", fields=" + fields + "]";
    }
}
