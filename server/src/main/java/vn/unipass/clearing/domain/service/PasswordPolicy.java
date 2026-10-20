package vn.unipass.clearing.domain.service;

import vn.unipass.clearing.domain.error.WeakPassword;

/** Password rule for new passwords: at least 8 characters with a lowercase, an uppercase, a digit and a special character. Source: SPECS Q-A12, N2. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;

    private PasswordPolicy() {
    }

    /** Rejects a password that breaks the rule. Source: N2. */
    public static void check(String raw) {
        if (raw == null || raw.codePointCount(0, raw.length()) < MIN_LENGTH) {
            throw new WeakPassword();
        }
        boolean lower = raw.codePoints().anyMatch(Character::isLowerCase);
        boolean upper = raw.codePoints().anyMatch(Character::isUpperCase);
        boolean digit = raw.codePoints().anyMatch(Character::isDigit);
        boolean special = raw.codePoints()
                .anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c));
        if (!(lower && upper && digit && special)) {
            throw new WeakPassword();
        }
    }
}
