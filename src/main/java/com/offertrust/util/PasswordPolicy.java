package com.offertrust.util;

import java.util.regex.Pattern;

/**
 * Simple password‑strength validator used during registration.
 *
 * Requirements (aligned with common security guidelines):
 *   • Minimum 8 characters
 *   • At least one upper‑case letter
 *   • At least one lower‑case letter
 *   • At least one digit
 *   • At least one special character (!@#$…)
 */
public final class PasswordPolicy {
    private static final Pattern PATTERN =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-={}" + "\\[\\]|:;\"'<>,.?/]).{8,}$");

    private PasswordPolicy() {
        // utility class – prevent instantiation
    }

    /**
     * Validates the supplied raw password.
     *
     * @param rawPassword the password entered by the user
     * @throws IllegalArgumentException if the password does not meet the policy
     */
    public static void validate(String rawPassword) {
        if (rawPassword == null || !PATTERN.matcher(rawPassword).matches()) {
            throw new IllegalArgumentException(
                "Password must be at least 8 characters and contain upper‑case, lower‑case, digit, and special character.");
        }
    }
}
