package com.pranav.erdb.validator.diagram;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.diagram.CreateDiagramDTO;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class CreateDiagramDataValidator extends Validator<CreateDiagramDTO> {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 500;
    private static final int MAX_CONTENT_BYTES = 1024 * 1024;

    private final Map<DiagramType, DiagramContentValidator> contentValidators = new EnumMap<>(DiagramType.class);

    public CreateDiagramDataValidator(List<DiagramContentValidator> contentValidators) {
        for (DiagramContentValidator contentValidator : contentValidators) {
            this.contentValidators.put(contentValidator.getSupportedType(), contentValidator);
        }
    }

    @Override
    public ValidationResponse validate(CreateDiagramDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();

        String name = data.getName() == null ? "" : data.getName().trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("name")
                    .message("Diagram name should be between 1 and " + MAX_NAME_LENGTH + " characters")
                    .build());
        }

        if (data.getDescription() != null && data.getDescription().trim().length() > MAX_DESCRIPTION_LENGTH) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("description")
                    .message("Description should be at most " + MAX_DESCRIPTION_LENGTH + " characters")
                    .build());
        }

        if (data.getContent() == null || !data.getContent().isObject()) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("content")
                    .message("Diagram content is required")
                    .build());
        } else if (data.getContent().toString().getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("content")
                    .message("Diagram content should be at most 1 MB")
                    .build());
        } else if (data.getType() != null && contentValidators.containsKey(data.getType())) {
            messages.addAll(contentValidators.get(data.getType()).validate(data.getContent()));
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }

    @Override
    public Class<CreateDiagramDTO> getSupportedClass() {
        return CreateDiagramDTO.class;
    }
}
