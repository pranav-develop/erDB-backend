package com.pranav.erdb.validator.sync;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.sync.SaveSyncSchemasDTO;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks the shape of the chosen schemas. Whether they exist isn't checked: a schema dropped
 * later is handled by the sync, which marks its entities missing.
 */
@Component
public class SaveSyncSchemasDataValidator extends Validator<SaveSyncSchemasDTO> {

    private static final int MAX_SCHEMAS = 100;
    /** Postgres identifiers are at most 63 bytes */
    private static final int MAX_IDENTIFIER_LENGTH = 63;

    @Override
    public ValidationResponse validate(SaveSyncSchemasDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();
        List<String> schemas = data.getSchemas();

        if (schemas == null || schemas.isEmpty()) {
            messages.add(message("Choose at least one schema"));
        } else if (schemas.size() > MAX_SCHEMAS) {
            messages.add(message("Choose at most " + MAX_SCHEMAS + " schemas"));
        } else if (schemas.stream().anyMatch(schema -> schema == null || schema.isBlank()
                || schema.length() > MAX_IDENTIFIER_LENGTH)) {
            messages.add(message("Schema names should be between 1 and " + MAX_IDENTIFIER_LENGTH + " characters"));
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }

    @Override
    public Class<SaveSyncSchemasDTO> getSupportedClass() {
        return SaveSyncSchemasDTO.class;
    }

    private static ValidationResponse.ValidationMessage message(String message) {
        return ValidationResponse.ValidationMessage.builder()
                .key("schemas")
                .message(message)
                .build();
    }
}
