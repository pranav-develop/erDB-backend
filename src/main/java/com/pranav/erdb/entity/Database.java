package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import com.pranav.erdb.entity.enums.DatabaseType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * A database an organization works with, one per environment (e.g. "Production").
 * How to reach it is kept separately in {@link DatabaseConnection}.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "org_database", uniqueConstraints = @UniqueConstraint(
        name = "uk_org_database_organization_id_environment",
        columnNames = {"organization_id", "environment"}))
public class Database extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 50)
    private String environment;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private DatabaseType type;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Organization organization;
}
