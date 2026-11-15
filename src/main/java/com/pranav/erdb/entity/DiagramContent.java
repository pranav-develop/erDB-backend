package com.pranav.erdb.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.sql.Timestamp;

/**
 * Content of a {@link Diagram}, sharing its primary key. Kept in its own table so the
 * JSON is only read when a single diagram is opened, never when listing.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class DiagramContent {

    @Id
    private String diagramId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diagram_id")
    private Diagram diagram;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private JsonNode content;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Timestamp updatedAt;
}
