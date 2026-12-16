package com.udyamsetu.service.auth;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import java.util.Set;

public final class ValidationHelper {

    public static final Set<String> SUPPORTED_LANGUAGES = Set.of("en", "hi", "ur", "mr");
    private static final PhoneNumberUtil PHONE_UTIL = PhoneNumberUtil.getInstance();

    private ValidationHelper() {}

    public static String normalizeIndianPhone(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("A valid Indian phone number is required");
        }
        try {
            Phonenumber.PhoneNumber parsed = PHONE_UTIL.parse(raw.trim(), "IN");
            if (parsed.getCountryCode() != 91 || !PHONE_UTIL.isValidNumber(parsed)) {
                throw new IllegalArgumentException("A valid Indian phone number is required");
            }
            return PHONE_UTIL.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164);
        } catch (NumberParseException ex) {
            throw new IllegalArgumentException("A valid Indian phone number is required");
        }
    }

    public static void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw new IllegalArgumentException("Password must be between 8 and 128 characters");
        }
        int categories = 0;
        if (password.chars().anyMatch(Character::isLowerCase)) categories++;
        if (password.chars().anyMatch(Character::isUpperCase)) categories++;
        if (password.chars().anyMatch(Character::isDigit)) categories++;
        if (password.chars().anyMatch(c -> !Character.isLetterOrDigit(c))) categories++;
        if (categories < 3) {
            throw new IllegalArgumentException("Password must use at least three character types");
        }
    }

    public static String cleanFullName(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Full name must contain at least two characters");
        }
        String collapsed = String.join(" ", value.trim().split("\\s+"));
        if (collapsed.length() < 2 || collapsed.length() > 120) {
            throw new IllegalArgumentException("Full name must contain at least two characters");
        }
        return collapsed;
    }

    public static String validateLanguage(String value) {
        if (value == null || !SUPPORTED_LANGUAGES.contains(value)) {
            throw new IllegalArgumentException("Unsupported language");
        }
        return value;
    }
}
