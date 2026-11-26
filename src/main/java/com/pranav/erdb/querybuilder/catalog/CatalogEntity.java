package com.pranav.erdb.querybuilder.catalog;

import java.util.List;
import java.util.Optional;

/**
 * An entity picked in a diagram, with its columns in table order.
 */
public record CatalogEntity(String id, String schemaName, String name, List<CatalogColumn> columns) {

    public Optional<CatalogColumn> column(String columnName) {
        return columns.stream().filter(column -> column.name().equals(columnName)).findFirst();
    }
}
