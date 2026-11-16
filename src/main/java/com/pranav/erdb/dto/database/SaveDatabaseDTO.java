package com.pranav.erdb.dto.database;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.pranav.erdb.entity.enums.DatabaseType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @param type omitted = POSTGRES
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SaveDatabaseDTO {
    private String name;
    private String environment;
    private DatabaseType type;
}
