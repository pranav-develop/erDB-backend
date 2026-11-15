package com.pranav.erdb.validator.diagram;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.diagram.CreateDiagramDTO;
import com.pranav.erdb.entity.enums.DiagramType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CreateDiagramDataValidatorTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CreateDiagramDataValidator validator =
            new CreateDiagramDataValidator(List.of(new VisualDiagramContentValidator()));

    @Test
    void acceptsValidVisualDiagram() {
        assertTrue(validate("Orders", null, visualContent()).isEmpty());
    }

    @Test
    void rejectsBlankAndTooLongName() {
        assertEquals("name", validate("   ", null, visualContent()).get(0).getKey());
        assertEquals("name", validate("a".repeat(101), null, visualContent()).get(0).getKey());
    }

    @Test
    void rejectsTooLongDescription() {
        assertEquals("description", validate("Orders", "d".repeat(501), visualContent()).get(0).getKey());
    }

    @Test
    void rejectsMissingOrNonObjectContent() {
        assertEquals("Diagram content is required", validate("Orders", null, null).get(0).getMessage());
        assertEquals("Diagram content is required",
                validate("Orders", null, objectMapper.createArrayNode()).get(0).getMessage());
    }

    @Test
    void rejectsVisualContentWithoutNodesAndEdgesLists() {
        ObjectNode content = objectMapper.createObjectNode();
        content.putArray("nodes");
        content.put("edges", "not-a-list");
        assertEquals("content", validate("Orders", null, content).get(0).getKey());
    }

    @Test
    void rejectsContentLargerThanOneMegabyte() {
        ObjectNode content = visualContent();
        content.put("padding", "x".repeat(1024 * 1024));
        assertEquals("Diagram content should be at most 1 MB", validate("Orders", null, content).get(0).getMessage());
    }

    private List<ValidationResponse.ValidationMessage> validate(String name, String description, com.fasterxml.jackson.databind.JsonNode content) {
        return validator.validate(CreateDiagramDTO.builder()
                .name(name)
                .description(description)
                .type(DiagramType.VISUAL)
                .content(content)
                .build()).getMessages();
    }

    private ObjectNode visualContent() {
        ObjectNode content = objectMapper.createObjectNode();
        content.putArray("nodes");
        content.putArray("edges");
        return content;
    }
}
