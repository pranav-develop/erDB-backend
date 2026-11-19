package com.pranav.erdb.sync;

import com.pranav.erdb.connection.TableInfo;
import com.pranav.erdb.entity.DbEntity;

import java.util.List;

/**
 * What a sync will change.
 *
 * @param added        tables with no entity yet
 * @param refreshed    entities to make match their table: changed columns, a cleared missing mark,
 *                     or a CREATED entity being linked
 * @param newlyMissing EXISTING entities whose table is gone, not yet marked missing
 * @param missingCount EXISTING entities in the chosen schemas whose table is gone, including newlyMissing
 * @param conflicts    tables skipped because a CREATED entity has their name but different columns
 */
public record SyncPlan(List<TableInfo> added, List<EntityRefresh> refreshed, List<DbEntity> newlyMissing,
                       int missingCount, List<SyncConflict> conflicts) {

    public record EntityRefresh(DbEntity entity, TableInfo table) {
    }
}
