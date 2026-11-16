package com.pranav.erdb.dto.connection;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.pranav.erdb.entity.enums.SslMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Connection details as entered. Also the body of a test of unsaved details.
 *
 * @param port     omitted = 5432
 * @param password empty or omitted = keep the stored password (required when there is none)
 * @param sslMode  omitted = REQUIRE
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SaveConnectionDTO {
    private String host;
    private Integer port;
    private String databaseName;
    private String username;
    @ToString.Exclude
    private String password;
    private SslMode sslMode;
}
