/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 19:55
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.validator;

import com.pranav.erdb.dto.auth.ValidationResponse;

public interface DataValidator<T> {
    ValidationResponse validate(T data);
    Class<T> getSupportedClass();
}
