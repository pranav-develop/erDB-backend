package com.pranav.erdb.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GeneralUtilsTest {

    @Test
    void validatePassword_acceptsPasswordMeetingPolicy() {
        assertNull(GeneralUtils.validatePassword("Secret@1"));
    }

    @Test
    void validatePassword_rejectsNullAndBlank() {
        assertEquals("Password is required", GeneralUtils.validatePassword(null));
        assertEquals("Password is required", GeneralUtils.validatePassword("   "));
    }

    @Test
    void validatePassword_rejectsShortPassword() {
        assertEquals("Password should be at least 7 characters", GeneralUtils.validatePassword("Ab@1"));
    }

    @Test
    void validatePassword_rejectsMissingSpecialCharacter() {
        assertEquals("Password should contain at least one special character", GeneralUtils.validatePassword("Secret12"));
    }

    @Test
    void validatePassword_rejectsMissingUppercase() {
        assertEquals("Password should contain at least one uppercase character", GeneralUtils.validatePassword("secret@1"));
    }

    @Test
    void normalizeEmail_trimsAndLowercases() {
        assertEquals("john@example.com", GeneralUtils.normalizeEmail("  John@Example.COM "));
        assertNull(GeneralUtils.normalizeEmail(null));
    }
}
