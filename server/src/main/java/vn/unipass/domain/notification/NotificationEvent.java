package vn.unipass.domain.notification;

import java.util.Map;
import java.util.UUID;
import vn.unipass.enums.NotificationTemplateCode;

/**
 * One business event that should become notifications. Exactly one of passengerId and userAccountId names the owner of
 * the business object (UNI-81 B15). Money is a long VND amount, never a float (CLAUDE.md "Locked business rules").
 * Source: .vibe/UNI-81/SPECS.md B4, B11, B15, Q7.
 */
public record NotificationEvent(
        NotificationTemplateCode code,
        UUID passengerId,
        UUID userAccountId,
        Map<String, String> text,
        Map<String, Long> money,
        Map<String, Object> payload) {

    /** Event for a passenger, the owner of the profile, ticket, ride or wallet. Source: UNI-81 B15. */
    public static NotificationEvent forPassenger(NotificationTemplateCode code, UUID passengerId, Map<String, String> text,
            Map<String, Long> money, Map<String, Object> payload) {
        return new NotificationEvent(code, passengerId, null, text, money, payload);
    }

    /** Staff event with amounts: the money map holds long VND values the template writes as 7.000đ. Source: UNI-81 B11, B15. */
    public static NotificationEvent forStaff(NotificationTemplateCode code, UUID userAccountId, Map<String, String> text,
            Map<String, Long> money, Map<String, Object> payload) {
        return new NotificationEvent(code, null, userAccountId, text, money, payload);
    }

    /** Event for a staff account, such as a settlement approver or the maker. Source: UNI-81 B15, Q19. */
    public static NotificationEvent forStaff(NotificationTemplateCode code, UUID userAccountId, Map<String, String> text,
            Map<String, Object> payload) {
        return new NotificationEvent(code, null, userAccountId, text, Map.of(), payload);
    }
}
