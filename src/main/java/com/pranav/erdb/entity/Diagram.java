package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import com.pranav.erdb.entity.enums.DiagramQueryStatus;
import com.pranav.erdb.entity.enums.DiagramType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.ColumnDefault;

/**
 * Diagram metadata only. The (potentially large) content lives in {@link DiagramContent},
 * so loading diagrams never pulls their JSON along.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(indexes = @Index(name = "idx_diagram_organization_id_updated_at", columnList = "organization_id, updated_at"))
public class Diagram extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private DiagramType type;

    /** Kept here (not on the content) so the list can show it without loading content */
    @Builder.Default
    @Column(nullable = false)
    @ColumnDefault("'NONE'")
    @Enumerated(EnumType.STRING)
    private DiagramQueryStatus queryStatus = DiagramQueryStatus.NONE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User createdBy;

    /** Where a VISUAL diagram's entities come from; set on create, never changed. Null for QUERY diagrams */
    @ManyToOne(fetch = FetchType.LAZY)
    private Database database;
}
