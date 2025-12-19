/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 21:17
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.validator;

import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.validator.auth.UserEmailPasswordDataValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class DataValidatorFactory {

    @Autowired
    private UserEmailPasswordDataValidator userEmailPasswordDataValidator;


    public <T> Validator getDataValidator(T validator) {
        if (validator.equals(EmailPasswordSignUpDTO.class)) {
            return userEmailPasswordDataValidator;
        }
        if (validator.equals(EmailPasswordLoginDTO.class)) {
            return  userEmailPasswordDataValidator;
        }
        return null;
    }
}
