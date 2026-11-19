package com.pranav.erdb.dto.entity;

import com.pranav.erdb.entity.enums.EntityOrigin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/**
 * List row for an entity, without its columns. Built by a JPQL constructor query; keep the
 * all-args constructor order in sync with DbEntityRepository.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntitySummaryDTO {
    private String id;
    private String schemaName;
    private String name;
    private String databaseId;
    private String databaseName;
    private String environment;
    private EntityOrigin origin;
    private long columnCount;
    /** When a sync first didn't find the table; null while it exists */
    private Timestamp missingSince;
    private Timestamp updatedAt;
}
