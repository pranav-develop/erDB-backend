package com.pranav.erdb.validator.auth;

import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserEmailPasswordLoginDataValidator extends Validator<EmailPasswordLoginDTO> {

    @Override
    public ValidationResponse validate(EmailPasswordLoginDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();

        if(!GeneralUtils.isEmailValid(data.getEmail())) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("email")
                    .message("Please enter a valid email")
                    .build());
        }

        if(GeneralUtils.isEmpty(data.getPassword())) {
            messages.add(ValidationResponse.ValidationMessage.builder().message("Password is required.").key("password").build());
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }

    @Override
    public Class<EmailPasswordLoginDTO> getSupportedClass() {
        return EmailPasswordLoginDTO.class;
    }
}
