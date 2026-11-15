package com.pranav.erdb.validator.diagram;

import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.entity.enums.DiagramType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * VISUAL content is the builder canvas: {"nodes": [...], "edges": [...]}.
 */
@Component
public class VisualDiagramContentValidator implements DiagramContentValidator {

    @Override
    public List<ValidationResponse.ValidationMessage> validate(JsonNode content) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();
        if (!content.path("nodes").isArray() || !content.path("edges").isArray()) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("content")
                    .message("Diagram content should contain nodes and edges lists")
                    .build());
        }
        return messages;
    }

    @Override
    public DiagramType getSupportedType() {
        return DiagramType.VISUAL;
    }
}
