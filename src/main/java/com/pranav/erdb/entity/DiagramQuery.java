package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import com.pranav.erdb.querybuilder.dialect.QueryDialect;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.sql.Timestamp;

/**
 * The stored query of a diagram for one database dialect: the last valid one generated.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_diagram_query_diagram_id_dialect",
        columnNames = {"diagram_id", "dialect"}))
public class DiagramQuery extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Diagram diagram;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private QueryDialect dialect;

    @Column(nullable = false, columnDefinition = "text")
    private String sql;

    /** Content fingerprint this query was generated from */
    @Column(nullable = false, length = 64)
    private String sourceFingerprint;

    @Column(nullable = false)
    private Timestamp generatedAt;
}
