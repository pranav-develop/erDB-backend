package com.pranav.erdb.sync;

import java.util.List;

/**
 * A table the sync skipped because an entity made in erDB has its name but different columns.
 */
public record SyncConflict(String entityId, String schemaName, String tableName,
                           List<ColumnDifference> differences) {
}
