package com.pranav.erdb.dto.connection;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionTestResultDTO {
    private boolean ok;
    private String message;
    /** null when the connection failed */
    private String serverVersion;
    private long latencyMs;
}
