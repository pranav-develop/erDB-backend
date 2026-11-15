package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Set;

/**
 * @param attributeType the frontend's EAttributeDataType, e.g. "VARCHAR" or "INTEGER"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AttributeNodeData(String attributeType) {

    private static final Set<String> NUMERIC_TYPES = Set.of("INTEGER", "TINY_INT");

    public ValueKind valueKind() {
        if (attributeType == null) {
            return ValueKind.TEXT;
        }
        if (NUMERIC_TYPES.contains(attributeType)) {
            return ValueKind.NUMBER;
        }
        return "BOOLEAN".equals(attributeType) ? ValueKind.BOOLEAN : ValueKind.TEXT;
    }
}
