package com.medassist.auth.service;

import com.medassist.common.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyValidatorTest {

    @Test
    void acceptsStrongPasswordAndRejectsWeakPasswords() {
        assertDoesNotThrow(() -> PasswordPolicyValidator.validate("SecurePass1@"));
        assertThrows(BadRequestException.class, () -> PasswordPolicyValidator.validate(null));
        assertThrows(BadRequestException.class, () -> PasswordPolicyValidator.validate("Short1@"));
        assertThrows(BadRequestException.class, () -> PasswordPolicyValidator.validate("alllowercase1@"));
        assertThrows(BadRequestException.class, () -> PasswordPolicyValidator.validate("ALLUPPERCASE1@"));
        assertThrows(BadRequestException.class, () -> PasswordPolicyValidator.validate("NoDigitsHere@"));
        assertThrows(BadRequestException.class, () -> PasswordPolicyValidator.validate("NoSpecialChar1"));
    }
}
