/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 19:56
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.validator.auth;

import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserEmailPasswordSignupDataValidator extends Validator<EmailPasswordSignUpDTO> {

    @Override
    public Class<EmailPasswordSignUpDTO> getSupportedClass() {
        return EmailPasswordSignUpDTO.class;
    }

    @Override
    public ValidationResponse validate(EmailPasswordSignUpDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();

        String password = GeneralUtils.validatePassword(data.getPassword());
        if(GeneralUtils.validatePassword(data.getPassword()) != null) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("password")
                    .message(password)
                    .build());
        }

        if(GeneralUtils.isEmailValid(data.getEmail())) {
            messages.add(ValidationResponse.ValidationMessage.builder()
                    .key("email")
                    .message("Please enter a valid email")
                    .build());
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }
}
