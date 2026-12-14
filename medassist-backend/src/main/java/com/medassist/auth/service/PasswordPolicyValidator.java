package com.medassist.auth.service;

import com.medassist.common.exception.BadRequestException;

public final class PasswordPolicyValidator {

    private PasswordPolicyValidator() {
    }

    public static void validate(String password) {
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new BadRequestException("Password must be between 8 and 128 characters");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }
        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            throw new BadRequestException(
                    "Password must include uppercase, lowercase, digit, and special character");
        }
    }
}
