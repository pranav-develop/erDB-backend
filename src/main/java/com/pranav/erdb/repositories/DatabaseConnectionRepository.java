package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.DatabaseConnection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;

@Repository
public interface DatabaseConnectionRepository extends JpaRepository<DatabaseConnection, String> {

    /**
     * Records a test of the saved details, unless they were changed while the test ran
     * (updatedAt no longer matches); a bulk update, so it doesn't bump updatedAt itself.
     *
     * @return 1 if recorded, 0 if the details changed
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DatabaseConnection c set c.lastTestedAt = :testedAt, c.lastTestOk = :ok, "
            + "c.lastTestMessage = :message, c.serverVersion = :serverVersion "
            + "where c.databaseId = :databaseId and c.updatedAt = :expectedUpdatedAt")
    int recordTestResult(@Param("databaseId") String databaseId,
                         @Param("expectedUpdatedAt") Timestamp expectedUpdatedAt,
                         @Param("testedAt") Timestamp testedAt,
                         @Param("ok") boolean ok,
                         @Param("message") String message,
                         @Param("serverVersion") String serverVersion);
}
