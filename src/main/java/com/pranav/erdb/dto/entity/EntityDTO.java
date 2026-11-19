package com.pranav.erdb.dto.entity;

import com.pranav.erdb.entity.enums.EntityOrigin;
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
public class EntityDTO {
    private String id;
    private String schemaName;
    private String name;
    private String databaseId;
    private String databaseName;
    private String environment;
    private EntityOrigin origin;
    /** When a sync first didn't find the table; null while it exists */
    private Timestamp missingSince;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    /** In table order */
    private List<EntityColumnDTO> columns;
}
