/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 19:38
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.service;

import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.UserPassword;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private DataValidatorFactory dataValidatorFactory;
    @Autowired
    private BCryptPasswordEncoder bCryptPasswordEncoder;
    @Autowired
    private UserService userService;

    private UserPassword generateUserPassword(String password) {
        final String passwordHash = bCryptPasswordEncoder.encode(password);
        return UserPassword.builder()
                .passwordHash(passwordHash).build();
    }

    public void signUpEmailPassword(EmailPasswordSignUpDTO emailPasswordSignUpDTO) throws ValidationException {

        Validator validator = dataValidatorFactory.getDataValidator(EmailPasswordSignUpDTO.class);

        ValidationResponse validationResponse = validator.validate(emailPasswordSignUpDTO);

        if(GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while signup", validationResponse);
        }

        System.out.println("Logged in");

        UserPassword password = this.generateUserPassword(emailPasswordSignUpDTO.getPassword());

        User user = User.builder()
                .email(emailPasswordSignUpDTO.getEmail())
                .name("User")
                .userPassword(password)
                .build();

        userService.createUser(user);
    }

    public void loginEmailPassword(EmailPasswordLoginDTO emailPasswordLoginDTO) throws ValidationException {
        Validator validator = dataValidatorFactory.getDataValidator(EmailPasswordLoginDTO.class);
    }
}
