package com.pranav.erdb.dto.diagram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.entity.enums.DiagramType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Create request. Organization comes from the path and creator from the token,
 * so the body has no id, organization or creator fields.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateDiagramDTO {
    private String name;
    private String description;
    private DiagramType type;
    private JsonNode content;
}
