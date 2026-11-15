package com.pranav.erdb.validator.diagram;

import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.entity.enums.DiagramType;

import java.util.List;

/**
 * Validates the content shape of one {@link DiagramType}. Adding a diagram type means
 * adding one implementation of this interface.
 */
public interface DiagramContentValidator {

    List<ValidationResponse.ValidationMessage> validate(JsonNode content);

    DiagramType getSupportedType();
}
