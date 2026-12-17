package vn.unipass.validator.password;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Password rules for every new password: sign-up, admin temporary password, change, reset.
 * Source: srs-01 UP-IAM-28, UNI-11 Q45, Q53; UNI-13 Q75.
 */
public class PasswordValidator implements ConstraintValidator<StrongPassword, String> {

    // srs-01 UP-IAM-28: at least 8 and at most 64 characters.
    private static final int MIN_CHARS = 8;
    private static final int MAX_CHARS = 64;
    // UNI-13 Q75: BCrypt only uses the first 72 bytes.
    private static final int MAX_UTF8_BYTES = 72;

    /** The rule a password breaks. */
    public enum Reason {
        TOO_SHORT,
        TOO_LONG_CHARS,
        TOO_LONG_BYTES,
        MISSING_UPPERCASE,
        MISSING_LOWERCASE,
        MISSING_DIGIT,
        MISSING_SPECIAL
    }

    // Bean Validation entry: null is left to @NotBlank; the 72-byte case reports PASSWORD_TOO_LONG (Q75).
    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return true;
        }
        Optional<Reason> violation = findViolation(password);
        if (violation.isEmpty()) {
            return true;
        }
        if (violation.get() == Reason.TOO_LONG_BYTES) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("PASSWORD_TOO_LONG").addConstraintViolation();
        }
        return false;
    }

    // The first rule the password breaks, or empty: 8–64 characters, at most 72 UTF-8 bytes, an uppercase letter,
    // a lowercase letter, a digit, and a special character = neither a letter nor a digit (UP-IAM-28, Q53, Q75).
    public static Optional<Reason> findViolation(String password) {
        if (password == null) {
            return Optional.of(Reason.TOO_SHORT);
        }
        int characters = password.codePointCount(0, password.length());
        if (characters < MIN_CHARS) {
            return Optional.of(Reason.TOO_SHORT);
        }
        if (characters > MAX_CHARS) {
            return Optional.of(Reason.TOO_LONG_CHARS);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_UTF8_BYTES) {
            return Optional.of(Reason.TOO_LONG_BYTES);
        }
        if (password.codePoints().noneMatch(Character::isUpperCase)) {
            return Optional.of(Reason.MISSING_UPPERCASE);
        }
        if (password.codePoints().noneMatch(Character::isLowerCase)) {
            return Optional.of(Reason.MISSING_LOWERCASE);
        }
        if (password.codePoints().noneMatch(Character::isDigit)) {
            return Optional.of(Reason.MISSING_DIGIT);
        }
        if (password.codePoints().allMatch(cp -> Character.isLetter(cp) || Character.isDigit(cp))) {
            return Optional.of(Reason.MISSING_SPECIAL);
        }
        return Optional.empty();
    }
}
