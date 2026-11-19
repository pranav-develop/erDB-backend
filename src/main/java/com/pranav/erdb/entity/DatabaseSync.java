package com.pranav.erdb.entity;

import com.pranav.erdb.entity.enums.SyncStatus;
import com.pranav.erdb.sync.SyncConflict;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Which schemas of a {@link Database} to sync entities from, and how the latest sync went.
 * Shares the database's id.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "database_sync")
public class DatabaseSync {

    @Id
    private String databaseId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "database_id")
    private Database database;

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "database_sync_schema", joinColumns = @JoinColumn(name = "database_id"))
    @Column(name = "schema_name", nullable = false, length = 63)
    private List<String> schemas = new ArrayList<>();

    /** Latest run; all null until the first sync */
    @Column(length = 20)
    @Enumerated(EnumType.STRING)
    private SyncStatus status;

    private Timestamp startedAt;

    private Timestamp finishedAt;

    /** Why the latest run failed */
    @Column(length = 500)
    private String message;

    private Integer addedCount;

    private Integer updatedCount;

    /** Entities in the chosen schemas whose table wasn't found */
    private Integer missingCount;

    /** Tables skipped by the latest successful run */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<SyncConflict> conflicts;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Timestamp updatedAt;
}
