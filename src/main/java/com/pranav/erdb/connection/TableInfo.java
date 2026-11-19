package com.pranav.erdb.connection;

import java.util.List;

/**
 * A table as read from a connected database, with its columns in table order.
 */
public record TableInfo(String schemaName, String name, List<ColumnInfo> columns) {
}
