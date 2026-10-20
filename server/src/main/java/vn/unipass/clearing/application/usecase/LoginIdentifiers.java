package vn.unipass.clearing.application.usecase;

import java.util.Locale;
import vn.unipass.clearing.domain.model.PhoneNumber;

/** Normalizes what the user typed as sign-in identifier. Source: SPECS P12, P22, srs-01 §3.2, docs/database/01-iam-rbac.md §4.1. */
final class LoginIdentifiers {

    private LoginIdentifiers() {
    }

    /**
     * A phone number becomes E.164 so 0… and +84… find the same account; an email is trimmed and lower-cased so letter case
     * does not matter (the citext column is compared as text when the parameter is bound as varchar). Source: P12, 01 §4.1.
     */
    static String normalize(String raw) {
        if (PhoneNumber.looksLikePhone(raw)) {
            return PhoneNumber.parse(raw).e164();
        }
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }
}
