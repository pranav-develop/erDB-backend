package com.pranav.erdb.dto.sync;

import com.pranav.erdb.entity.enums.SyncStatus;
import com.pranav.erdb.sync.SyncConflict;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseSyncDTO {
    /** Chosen schemas, by name; empty until chosen */
    private List<String> schemas;
    /** Null until the first sync */
    private LastRun lastRun;
    /** Tables the latest successful sync skipped */
    private List<SyncConflict> conflicts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LastRun {
        private SyncStatus status;
        private Timestamp startedAt;
        private Timestamp finishedAt;
        /** Why it failed */
        private String message;
        /** Counts from the latest successful sync; null before one */
        private Integer added;
        private Integer updated;
        private Integer missing;
    }
}
