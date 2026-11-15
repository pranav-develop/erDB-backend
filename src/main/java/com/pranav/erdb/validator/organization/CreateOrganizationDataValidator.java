package com.pranav.erdb.validator.organization;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.organization.CreateOrganizationDTO;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class CreateOrganizationDataValidator extends Validator<CreateOrganizationDTO> {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 50;

    @Override
    public ValidationResponse validate(CreateOrganizationDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();

        String name = data.getName() == null ? "" : data.getName().trim();
        if (name.length() < MIN_NAME_LENGTH || name.length() > MAX_NAME_LENGTH) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("name")
                    .message("Organization name should be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH + " characters")
                    .build());
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }

    @Override
    public Class<CreateOrganizationDTO> getSupportedClass() {
        return CreateOrganizationDTO.class;
    }
}
