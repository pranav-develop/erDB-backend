package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.DatabaseSync;
import com.pranav.erdb.entity.enums.SyncStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public interface DatabaseSyncRepository extends JpaRepository<DatabaseSync, String> {

    /**
     * Marks a sync as running, unless one already is; a run started before {@code staleBefore}
     * is treated as abandoned.
     *
     * @return 1 if claimed, 0 if a sync is running
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DatabaseSync s set s.status = :running, s.startedAt = :startedAt, s.finishedAt = null, "
            + "s.message = null where s.databaseId = :databaseId "
            + "and (s.status is null or s.status <> :running or s.startedAt < :staleBefore)")
    int claim(@Param("databaseId") String databaseId,
              @Param("running") SyncStatus running,
              @Param("startedAt") Timestamp startedAt,
              @Param("staleBefore") Timestamp staleBefore);

    /**
     * Ends the run started at {@code startedAt} as failed; does nothing if a newer run has taken over.
     * Earlier counts and conflicts are kept.
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DatabaseSync s set s.status = :failed, s.finishedAt = :finishedAt, s.message = :message "
            + "where s.databaseId = :databaseId and s.startedAt = :startedAt")
    int recordFailure(@Param("databaseId") String databaseId,
                      @Param("failed") SyncStatus failed,
                      @Param("startedAt") Timestamp startedAt,
                      @Param("finishedAt") Timestamp finishedAt,
                      @Param("message") String message);

    @Query("select schemaName from DatabaseSync s join s.schemas schemaName where s.databaseId = :databaseId")
    List<String> findSchemas(@Param("databaseId") String databaseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from DatabaseSync s where s.databaseId = :databaseId")
    Optional<DatabaseSync> findForUpdate(@Param("databaseId") String databaseId);
}
