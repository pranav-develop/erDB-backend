package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * A column of a {@link DbEntity}.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "db_entity_column", uniqueConstraints = @UniqueConstraint(
        name = "uk_db_entity_column_entity_id_name",
        columnNames = {"entity_id", "name"}))
public class DbEntityColumn extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private DbEntity entity;

    @Column(nullable = false, length = 63)
    private String name;

    /** The database's own type text, e.g. "varchar(255)" or "timestamptz" */
    @Column(nullable = false, length = 100)
    private String dataType;

    @Column(nullable = false)
    private boolean nullable;

    @Column(nullable = false)
    private boolean primaryKey;

    /** Order of the column in the table, starting at 1 */
    @Column(nullable = false)
    private int position;
}
