package vn.unipass.clearing.domain.model;

import java.util.Locale;
import java.util.regex.Pattern;
import vn.unipass.clearing.domain.error.InvalidEmail;

/** An email address in lower case, at most 150 characters. Source: SPECS Q-A39, docs/database/03-passenger-identity-entitlement.md §4.1 (Email varchar(150)). */
public record EmailAddress(String value) {

    public static final int MAX_LENGTH = 150;
    private static final Pattern SHAPE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** Trims, lower-cases and checks the x@y.z shape and length; anything else is an invalid email. Source: Q-A39, U25. */
    public static EmailAddress parse(String raw) {
        if (raw == null) {
            throw new InvalidEmail();
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !SHAPE.matcher(value).matches()) {
            throw new InvalidEmail();
        }
        return new EmailAddress(value);
    }
}
