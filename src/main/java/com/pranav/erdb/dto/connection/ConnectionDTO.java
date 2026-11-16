package com.pranav.erdb.dto.connection;

import com.pranav.erdb.entity.enums.SslMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/**
 * Saved connection details. The password is never returned, only whether one is stored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionDTO {
    private String host;
    private int port;
    private String databaseName;
    private String username;
    private SslMode sslMode;
    private boolean hasPassword;
    /** Latest test of these details; null until tested */
    private LastTest lastTest;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LastTest {
        private boolean ok;
        private String message;
        private String serverVersion;
        private Timestamp testedAt;
    }
}
