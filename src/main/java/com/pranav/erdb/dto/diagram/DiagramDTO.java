package com.pranav.erdb.dto.diagram;

import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.entity.enums.DiagramQueryStatus;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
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
public class DiagramDTO {
    private String id;
    private String name;
    private String description;
    private DiagramType type;
    private JsonNode content;
    private String createdByName;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private DiagramQueryStatus queryStatus;
    /** Where the entities come from; null for QUERY diagrams */
    private String databaseId;
    private String databaseName;
    /** Problems in the current content; empty unless queryStatus is INVALID */
    private List<NodeIssue> validationErrors;
    /** Last valid query per dialect; kept while the current content is INVALID */
    private List<DiagramQueryDTO> queries;
}
