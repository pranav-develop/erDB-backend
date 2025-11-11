/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 20:57
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.utils;

import java.util.Collection;
import java.util.regex.Pattern;

public class GeneralUtils {

    public static boolean isEmpty(String s) {
        return s == null || s.trim().length() == 0;
    }

    public static boolean isEmpty(Collection<?> list) {
        return list == null || list.isEmpty();
    }

    public static boolean isEmailValid(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@" +
                "(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";

        // Compile the regex
        Pattern p = Pattern.compile(emailRegex);

        // Check if email matches the pattern
        return email != null && p.matcher(email).matches();
    }

    public static String validatePassword(String password) {
        if (password.length() < 7) {
            return "Password should be at least 7 characters";
        }
        if (!password.matches("(?=.*[@$!%*?&])")) {
            return "Password should contain at least one special character";
        }
        if(password.matches("(?=.*[A-Z])")) {
            return "Password should contain at least on Uppercase character";
        }
        return null;
    }
}
