package com.pranav.erdb.querybuilder.catalog;

import com.pranav.erdb.querybuilder.graph.data.ValueKind;

import java.util.Locale;
import java.util.Set;

/**
 * A column of an entity picked in a diagram.
 *
 * @param dataType the database's own type text, e.g. "character varying(20)"
 */
public record CatalogColumn(String name, String dataType, boolean primaryKey) {

    /** Postgres number types, by the names format_type gives and their common short forms */
    private static final Set<String> NUMBER_TYPES = Set.of("smallint", "integer", "bigint", "int", "int2", "int4",
            "int8", "real", "double precision", "float4", "float8", "smallserial", "serial", "bigserial");

    public ValueKind valueKind() {
        String type = dataType == null ? "" : dataType.trim().toLowerCase(Locale.ROOT);
        if (type.endsWith("[]")) {
            return ValueKind.TEXT;
        }
        if (NUMBER_TYPES.contains(type) || type.startsWith("numeric") || type.startsWith("decimal")) {
            return ValueKind.NUMBER;
        }
        return type.equals("boolean") || type.equals("bool") ? ValueKind.BOOLEAN : ValueKind.TEXT;
    }
}
