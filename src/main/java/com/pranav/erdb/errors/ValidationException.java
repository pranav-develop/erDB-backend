/*
 * Author: Pranav Shukla
 * Created On: 2025/11/11 22:50
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.errors;

import com.pranav.erdb.dto.auth.ValidationResponse;

public class ValidationException extends Exception {

    ValidationResponse validationResponse;

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, ValidationResponse validationResponse) {
        super(message);
        this.validationResponse = validationResponse;
    }
}
