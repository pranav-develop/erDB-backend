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

    /**
     * Fingerprint of the query-relevant part of the content when the query was last checked;
     * a save with the same fingerprint skips regeneration. Null until first checked.
     */
    @Column(length = 64)
    private String queryFingerprint;

    /** Problems found in the current content, as a list of {nodeId, message}; null when none */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode validationErrors;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Timestamp updatedAt;
}
