package vn.unipass.clearing.domain.model;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vn.unipass.clearing.domain.error.InvalidPhoneNumber;

/**
 * A Vietnamese mobile number in E.164 form: +84, a mobile prefix 3, 5, 7, 8 or 9, then eight digits.
 * Source: SPECS P12, P22, Q-A23 («validate theo form số việt nam»); 10-digit mobile numbering with 03/05/07/08/09 prefixes after QĐ 798/QĐ-BTTTT (2018).
 */
public record PhoneNumber(String e164) {

    private static final Pattern ACCEPTED = Pattern.compile("^(?:0|\\+84)([35789]\\d{8})$");

    /** Accepts 0… or +84… in the Vietnamese mobile format and returns the +84 form. Source: P12, Q-A23. */
    public static PhoneNumber parse(String raw) {
        if (raw == null) {
            throw new InvalidPhoneNumber();
        }
        Matcher matcher = ACCEPTED.matcher(raw.trim());
        if (!matcher.matches()) {
            throw new InvalidPhoneNumber();
        }
        return new PhoneNumber("+84" + matcher.group(1));
    }

    /** Tells whether the text has the accepted phone shape, so sign-in can normalize it. Source: P12. */
    public static boolean looksLikePhone(String raw) {
        return raw != null && ACCEPTED.matcher(raw.trim()).matches();
    }
}
