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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.Collection;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
public class GeneralUtils {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final Pattern SPECIAL_CHARACTER_PATTERN = Pattern.compile("[@$!%*?&]");
    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");

    public static boolean isEmpty(Long value) {
        return value == null || value == 0L;
    }

    public static<T> boolean isEmpty(T value) {
        return value == null;
    }

    public static boolean isEmpty(BigDecimal value) {
        return value == null || value.compareTo(BigDecimal.ZERO) == 0;
    }

    public static boolean isEmpty(Timestamp timestamp) {
        return timestamp == null || timestamp.getTime() == 0;
    }

    public static boolean isEmpty(Integer value) {
        return value == null || value == 0;
    }

    public static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    public static boolean isEmpty(Collection<?> c) {
        return c == null || c.isEmpty();
    }

    public static boolean isEmailValid(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@" +
                "(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";

        // Compile the regex
        Pattern p = Pattern.compile(emailRegex);

        // Check if email matches the pattern
        return email != null && p.matcher(email).matches();
    }

    /**
     * Case-insensitive "contains" LIKE pattern (use with ESCAPE '\\'). LIKE wildcards in the text are
     * escaped, so searching "100%" matches the literal text. No text matches everything.
     */
    public static String toContainsPattern(String text, int maxLength) {
        if (text == null || text.isBlank()) {
            return "%";
        }
        String trimmed = text.trim().toLowerCase();
        if (trimmed.length() > maxLength) {
            trimmed = trimmed.substring(0, maxLength);
        }
        String escaped = trimmed.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    public static String validatePassword(String password) {
        if (password == null || password.isBlank()) {
            return "Password is required";
        }
        if (password.length() < 7) {
            return "Password should be at least 7 characters";
        }
        if (!SPECIAL_CHARACTER_PATTERN.matcher(password).find()) {
            return "Password should contain at least one special character";
        }
        if (!UPPERCASE_PATTERN.matcher(password).find()) {
            return "Password should contain at least one uppercase character";
        }
        return null;
    }

    public static String convertToJson(Object value) throws JsonProcessingException {
        return objectMapper.writeValueAsString(value);
    }

    public static<T> T convertToObject(String str, Class<T> clazz) {
        try {
            return objectMapper.readValue(str, clazz);
        } catch (IOException e) {
            log.error("Error converting string to object", e);
            return null;
        }
    }

    public static Map<String, Object> convertJsonToMap(String json) throws JsonProcessingException {
        if (json == null || json.isEmpty()) {
            return Map.of();
        }
        return objectMapper.readValue(json,
                new TypeReference<Map<String, Object>>() {});
    }

    public static Map<String, String> convertJsonToStringMap(String json) throws JsonProcessingException {
        if (json == null || json.isEmpty()) {
            return Map.of();
        }
        return objectMapper.readValue(json,
                new TypeReference<Map<String, String>>() {});
    }
}
