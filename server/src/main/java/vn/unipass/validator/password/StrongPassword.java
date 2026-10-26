package vn.unipass.validator.password;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A new password (sign-up, change, reset) must pass srs-01 UP-IAM-28 and stay within 72 UTF-8 bytes (UNI-13 Q75).
 * The message is an ErrorCode key, mapped by GlobalExceptionHandler; the 72-byte case uses PASSWORD_TOO_LONG.
 */
@Documented
@Constraint(validatedBy = PasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default "PASSWORD_POLICY_VIOLATION";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
