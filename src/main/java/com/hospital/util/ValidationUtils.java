package com.hospital.util;

import com.hospital.exception.ValidationException;

import java.math.BigDecimal;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Shared validation helpers for domain services and UI inputs.
 */
public final class ValidationUtils {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+0-9\\-\\s()]{7,20}$");
    private static final Set<String> VALID_BLOOD_GROUPS = Set.of(
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    );

    private ValidationUtils() {}

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validatePhone(String phone, String fieldName) {
        String trimmed = requireNonBlank(phone, fieldName);
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " must be 7-20 valid phone characters.");
        }
        return trimmed;
    }

    public static String validateOptionalEmail(String email, String fieldName) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        String trimmed = email.trim();
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " is not a valid email address.");
        }
        return trimmed;
    }

    public static String validateRequiredEmail(String email, String fieldName) {
        String trimmed = requireNonBlank(email, fieldName);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(fieldName + " is not a valid email address.");
        }
        return trimmed;
    }

    public static String validateBloodGroup(String bloodGroup) {
        String normalized = requireNonBlank(bloodGroup, "Blood group").toUpperCase();
        if (!VALID_BLOOD_GROUPS.contains(normalized)) {
            throw new ValidationException("Blood group must be one of " + VALID_BLOOD_GROUPS + ".");
        }
        return normalized;
    }

    public static BigDecimal requireNonNegative(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(fieldName + " must be zero or positive.");
        }
        return amount;
    }

    public static BigDecimal requirePositive(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return amount;
    }

    public static int requirePositiveInt(int value, String fieldName) {
        if (value <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return value;
    }
}
