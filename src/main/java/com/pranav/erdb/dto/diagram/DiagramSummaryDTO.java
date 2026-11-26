package com.pranav.erdb.dto.diagram;

import com.pranav.erdb.entity.enums.DiagramQueryStatus;
import com.pranav.erdb.entity.enums.DiagramType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/**
 * List row for a diagram. Built directly by a JPQL constructor query, so it must
 * keep the all-args constructor order in sync with DiagramRepository.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiagramSummaryDTO {
    private String id;
    private String name;
    private String description;
    private DiagramType type;
    private String createdByName;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private DiagramQueryStatus queryStatus;
    /** Null for QUERY diagrams */
    private String databaseId;
    private String databaseName;
}
