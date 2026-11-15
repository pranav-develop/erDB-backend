package com.pranav.erdb.validator.diagram;

import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.entity.enums.DiagramType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * QUERY content is SQL written by the user: {"sql": "..."}. It is stored as the query as-is,
 * so only presence is checked here; it is not parsed.
 */
@Component
public class QueryDiagramContentValidator implements DiagramContentValidator {

    @Override
    public List<ValidationResponse.ValidationMessage> validate(JsonNode content) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();
        JsonNode sql = content.path("sql");
        if (!sql.isTextual() || sql.asText().isBlank()) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("content")
                    .message("Write the query's SQL")
                    .build());
        }
        return messages;
    }

    @Override
    public DiagramType getSupportedType() {
        return DiagramType.QUERY;
    }
}
