/*
 * Author: Pranav Shukla
 * Created On: 2026/03/07 14:27
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class UserContext {
    private String userId;
    private String name;
    private String email;
}
