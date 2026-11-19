package com.pranav.erdb.sync;

import com.pranav.erdb.connection.ColumnInfo;
import com.pranav.erdb.connection.TableInfo;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.DbEntityColumn;
import com.pranav.erdb.entity.enums.EntityOrigin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Works out what a sync changes, from the entities erDB has and the tables just read. Changes nothing itself.
 * <ul>
 *     <li>A table with no entity becomes a new EXISTING entity.</li>
 *     <li>An EXISTING entity is made to match its table, and un-marked if it was missing.</li>
 *     <li>An EXISTING entity whose table is gone is marked missing, never deleted.</li>
 *     <li>A CREATED entity whose columns match its table exactly (order aside) is linked and becomes
 *     EXISTING; if they differ, the table is skipped and reported as a conflict.</li>
 *     <li>Entities outside the chosen schemas, and CREATED entities with no table, are left alone.</li>
 * </ul>
 */
public final class SyncPlanner {

    private SyncPlanner() {
    }

    public static SyncPlan plan(Collection<String> schemas, List<DbEntity> entities,
                                Map<String, List<DbEntityColumn>> columnsByEntityId, List<TableInfo> tables) {
        Map<TableKey, TableInfo> tablesByKey = tables.stream().collect(Collectors.toMap(
                table -> new TableKey(table.schemaName(), table.name()), Function.identity(),
                (first, second) -> first, LinkedHashMap::new));
        Set<String> chosenSchemas = new HashSet<>(schemas);
        Set<TableKey> matched = new HashSet<>();

        List<SyncPlan.EntityRefresh> refreshed = new ArrayList<>();
        List<DbEntity> newlyMissing = new ArrayList<>();
        List<SyncConflict> conflicts = new ArrayList<>();
        int missingCount = 0;

        for (DbEntity entity : entities) {
            if (!chosenSchemas.contains(entity.getSchemaName())) {
                continue;
            }
            TableKey key = new TableKey(entity.getSchemaName(), entity.getName());
            TableInfo table = tablesByKey.get(key);
            List<DbEntityColumn> columns = columnsByEntityId.getOrDefault(entity.getId(), List.of());

            if (table != null) {
                matched.add(key);
            }
            if (entity.getOrigin() == EntityOrigin.EXISTING) {
                if (table == null) {
                    missingCount++;
                    if (entity.getMissingSince() == null) {
                        newlyMissing.add(entity);
                    }
                } else if (entity.getMissingSince() != null || !sameColumns(columns, table.columns())) {
                    refreshed.add(new SyncPlan.EntityRefresh(entity, table));
                }
            } else if (table != null) {
                List<ColumnDifference> differences = differences(columns, table.columns());
                if (differences.isEmpty()) {
                    refreshed.add(new SyncPlan.EntityRefresh(entity, table));
                } else {
                    conflicts.add(new SyncConflict(entity.getId(), table.schemaName(), table.name(), differences));
                }
            }
        }

        List<TableInfo> added = tablesByKey.entrySet().stream()
                .filter(entry -> !matched.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        return new SyncPlan(added, refreshed, newlyMissing, missingCount, conflicts);
    }

    /** Exactly the same, order included */
    private static boolean sameColumns(List<DbEntityColumn> columns, List<ColumnInfo> tableColumns) {
        Set<ColumnInfo> current = columns.stream()
                .map(column -> new ColumnInfo(column.getName(), column.getDataType(), column.isNullable(),
                        column.isPrimaryKey(), column.getPosition()))
                .collect(Collectors.toSet());
        return current.equals(new HashSet<>(tableColumns));
    }

    /**
     * Column by column, ignoring order; types compared ignoring case and surrounding spaces.
     * Table columns first, in table order, then columns only in erDB.
     */
    static List<ColumnDifference> differences(List<DbEntityColumn> columns, List<ColumnInfo> tableColumns) {
        Map<String, DbEntityColumn> erdbByName = new LinkedHashMap<>();
        columns.stream()
                .sorted((a, b) -> Integer.compare(a.getPosition(), b.getPosition()))
                .forEach(column -> erdbByName.put(column.getName(), column));

        List<ColumnDifference> differences = new ArrayList<>();
        for (ColumnInfo tableColumn : tableColumns) {
            DbEntityColumn column = erdbByName.remove(tableColumn.name());
            String databaseValue = describe(tableColumn.dataType(), tableColumn.nullable(), tableColumn.primaryKey());
            if (column == null) {
                differences.add(new ColumnDifference(tableColumn.name(), databaseValue, null));
            } else if (!sameType(column.getDataType(), tableColumn.dataType())
                    || column.isNullable() != tableColumn.nullable()
                    || column.isPrimaryKey() != tableColumn.primaryKey()) {
                differences.add(new ColumnDifference(tableColumn.name(), databaseValue,
                        describe(column.getDataType(), column.isNullable(), column.isPrimaryKey())));
            }
        }
        for (DbEntityColumn column : erdbByName.values()) {
            differences.add(new ColumnDifference(column.getName(), null,
                    describe(column.getDataType(), column.isNullable(), column.isPrimaryKey())));
        }
        return differences;
    }

    private static boolean sameType(String erdbType, String databaseType) {
        return Objects.requireNonNullElse(erdbType, "").trim().equalsIgnoreCase(databaseType.trim());
    }

    private static String describe(String dataType, boolean nullable, boolean primaryKey) {
        return dataType + (nullable ? "" : ", not null") + (primaryKey ? ", primary key" : "");
    }

    private record TableKey(String schemaName, String name) {
    }
}
