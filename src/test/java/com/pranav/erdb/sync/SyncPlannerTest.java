package com.pranav.erdb.sync;

import com.pranav.erdb.connection.ColumnInfo;
import com.pranav.erdb.connection.TableInfo;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.DbEntityColumn;
import com.pranav.erdb.entity.enums.EntityOrigin;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SyncPlannerTest {

    private static final List<String> SCHEMAS = List.of("public");

    private final Map<String, List<DbEntityColumn>> columns = new HashMap<>();

    private DbEntity entity(String id, String name, EntityOrigin origin, Timestamp missingSince,
                            ColumnInfo... entityColumns) {
        DbEntity entity = DbEntity.builder().id(id).schemaName("public").name(name).origin(origin)
                .missingSince(missingSince).build();
        columns.put(id, java.util.Arrays.stream(entityColumns)
                .<DbEntityColumn>map(column -> DbEntityColumn.builder().entity(entity).name(column.name())
                        .dataType(column.dataType()).nullable(column.nullable()).primaryKey(column.primaryKey())
                        .position(column.position()).build())
                .toList());
        return entity;
    }

    private static TableInfo table(String name, ColumnInfo... tableColumns) {
        return new TableInfo("public", name, List.of(tableColumns));
    }

    private static ColumnInfo id(int position) {
        return new ColumnInfo("id", "integer", false, true, position);
    }

    private static ColumnInfo total(String type, int position) {
        return new ColumnInfo("total", type, true, false, position);
    }

    @Test
    void newTableIsAdded() {
        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(), columns, List.of(table("orders", id(1))));

        assertEquals(List.of("orders"), plan.added().stream().map(TableInfo::name).toList());
        assertTrue(plan.refreshed().isEmpty());
    }

    @Test
    void unchangedExistingEntityIsLeftAlone() {
        DbEntity orders = entity("e1", "orders", EntityOrigin.EXISTING, null, id(1), total("numeric", 2));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(orders), columns,
                List.of(table("orders", id(1), total("numeric", 2))));

        assertTrue(plan.added().isEmpty());
        assertTrue(plan.refreshed().isEmpty());
        assertTrue(plan.newlyMissing().isEmpty());
    }

    @Test
    void changedExistingEntityIsRefreshed() {
        DbEntity orders = entity("e1", "orders", EntityOrigin.EXISTING, null, id(1), total("numeric", 2));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(orders), columns,
                List.of(table("orders", id(1), total("numeric(10,2)", 2))));

        assertEquals(1, plan.refreshed().size());
        assertSame(orders, plan.refreshed().get(0).entity());
    }

    @Test
    void reorderedColumnsRefreshAnExistingEntity() {
        DbEntity orders = entity("e1", "orders", EntityOrigin.EXISTING, null, id(1), total("numeric", 2));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(orders), columns,
                List.of(table("orders", total("numeric", 1), id(2))));

        assertEquals(1, plan.refreshed().size());
    }

    @Test
    void existingEntityWithoutTableIsMarkedMissingOnce() {
        DbEntity gone = entity("e1", "gone", EntityOrigin.EXISTING, null, id(1));
        DbEntity alreadyGone = entity("e2", "old", EntityOrigin.EXISTING, new Timestamp(1), id(1));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(gone, alreadyGone), columns, List.of());

        assertEquals(List.of(gone), plan.newlyMissing());
        assertEquals(2, plan.missingCount());
        assertTrue(plan.added().isEmpty());
    }

    @Test
    void missingEntityWhoseTableIsBackIsRefreshed() {
        DbEntity orders = entity("e1", "orders", EntityOrigin.EXISTING, new Timestamp(1), id(1));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(orders), columns, List.of(table("orders", id(1))));

        assertEquals(1, plan.refreshed().size());
        assertEquals(0, plan.missingCount());
    }

    @Test
    void createdEntityWithSameColumnsIsLinkedWhateverTheOrderAndTypeCase() {
        DbEntity orders = entity("e1", "orders", EntityOrigin.CREATED, null, total(" NUMERIC ", 1), id(2));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(orders), columns,
                List.of(table("orders", id(1), total("numeric", 2))));

        assertEquals(1, plan.refreshed().size());
        assertTrue(plan.conflicts().isEmpty());
        assertTrue(plan.added().isEmpty());
    }

    @Test
    void createdEntityWithDifferentColumnsIsAConflictAndTheTableIsSkipped() {
        DbEntity orders = entity("e1", "orders", EntityOrigin.CREATED, null,
                id(1), total("numeric", 2), new ColumnInfo("note", "text", true, false, 3));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(orders), columns,
                List.of(table("orders", id(1), total("numeric(10,2)", 2),
                        new ColumnInfo("created_at", "timestamp", false, false, 3))));

        assertTrue(plan.added().isEmpty());
        assertTrue(plan.refreshed().isEmpty());
        assertEquals(List.of(new SyncConflict("e1", "public", "orders", List.of(
                new ColumnDifference("total", "numeric(10,2)", "numeric"),
                new ColumnDifference("created_at", "timestamp, not null", null),
                new ColumnDifference("note", null, "text")))), plan.conflicts());
    }

    @Test
    void createdEntityWithoutTableIsLeftAlone() {
        DbEntity planned = entity("e1", "planned", EntityOrigin.CREATED, null, id(1));

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(planned), columns, List.of());

        assertTrue(plan.newlyMissing().isEmpty());
        assertEquals(0, plan.missingCount());
    }

    @Test
    void entitiesOutsideTheChosenSchemasAreLeftAlone() {
        DbEntity other = DbEntity.builder().id("e1").schemaName("audit").name("log")
                .origin(EntityOrigin.EXISTING).build();

        SyncPlan plan = SyncPlanner.plan(SCHEMAS, List.of(other), columns, List.of());

        assertTrue(plan.newlyMissing().isEmpty());
        assertEquals(0, plan.missingCount());
    }
}
