package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import com.pranav.erdb.entity.enums.EntityOrigin;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.sql.Timestamp;

/**
 * A table of a {@link Database}, called an "entity" in the UI. Prefixed to avoid confusion with JPA's @Entity.
 * Columns are loaded separately ({@link DbEntityColumn}) so lists never pull them in.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "db_entity", uniqueConstraints = @UniqueConstraint(
        name = "uk_db_entity_database_id_schema_name_name",
        columnNames = {"database_id", "schema_name", "name"}))
public class DbEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Database database;

    @Builder.Default
    @Column(nullable = false, length = 63)
    private String schemaName = "public";

    @Column(nullable = false, length = 63)
    private String name;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private EntityOrigin origin;

    /** When a sync first didn't find this entity's table; null while the table exists */
    private Timestamp missingSince;
}
