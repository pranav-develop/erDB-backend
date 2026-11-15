package com.pranav.erdb.dto.diagram;

import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.entity.enums.DiagramType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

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
}
