package com.pranav.erdb.validator.database;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.database.SaveDatabaseDTO;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SaveDatabaseDataValidator extends Validator<SaveDatabaseDTO> {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_ENVIRONMENT_LENGTH = 50;

    @Override
    public ValidationResponse validate(SaveDatabaseDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();

        String name = data.getName() == null ? "" : data.getName().trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("name")
                    .message("Database name should be between 1 and " + MAX_NAME_LENGTH + " characters")
                    .build());
        }

        String environment = data.getEnvironment() == null ? "" : data.getEnvironment().trim();
        if (environment.isEmpty() || environment.length() > MAX_ENVIRONMENT_LENGTH) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("environment")
                    .message("Environment should be between 1 and " + MAX_ENVIRONMENT_LENGTH + " characters")
                    .build());
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }

    @Override
    public Class<SaveDatabaseDTO> getSupportedClass() {
        return SaveDatabaseDTO.class;
    }
}
