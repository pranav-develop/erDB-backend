package com.pranav.erdb.dto.database;

import com.pranav.erdb.entity.enums.DatabaseType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseDTO {
    private String id;
    private String name;
    private String environment;
    private DatabaseType type;
    private long entityCount;
    private Timestamp createdAt;
    private ConnectionStatus connectionStatus;
    /** When the saved connection details were last tested; null if never */
    private Timestamp lastTestedAt;

    /**
     * Used by the JPQL constructor query in DatabaseRepository; keep the parameter order in sync.
     *
     * @param connectionId null when the database has no connection details
     */
    public DatabaseDTO(String id, String name, String environment, DatabaseType type, long entityCount,
                       Timestamp createdAt, String connectionId, Boolean lastTestOk, Timestamp lastTestedAt) {
        this(id, name, environment, type, entityCount, createdAt,
                ConnectionStatus.of(connectionId != null, lastTestOk), lastTestedAt);
    }
}
