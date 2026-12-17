package vn.unipass.service.calculator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Optional;
import java.util.regex.Pattern;
import vn.unipass.enums.NotificationTemplateCode;

/**
 * The button of a notification mail: its label and the web page path, from the event code and the ids in the stored
 * payload. The paths are the same table as the web's notificationLink.ts, so a click in the mail and a click in the bell
 * open the same page. A missing or malformed id falls back to the list page; an id that is not a UUID is never used.
 * Pure logic, no Spring state, no I/O. Source: .vibe/UNI-98/SPECS.md section 5 (button table), Q4 A, Q11 A.
 */
public final class NotificationDeepLink {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern UUID_TEXT = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    /** The button label and the path on the web origin, starting with a slash. */
    public record Link(String label, String path) {}

    private NotificationDeepLink() {
    }

    // The button of the notification whose payload this is, or empty when the payload names no known event (SPECS section 5).
    public static Optional<Link> of(String payloadJson) {
        JsonNode payload = read(payloadJson);
        String name = textOf(payload, "code");
        if (name == null) {
            return Optional.empty();
        }
        NotificationTemplateCode code;
        try {
            code = NotificationTemplateCode.valueOf(name);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        String runId = idOf(payload, "settlementRunId");
        String statementId = idOf(payload, "operatorStatementId");
        return Optional.of(switch (code) {
            case SETTLEMENT_PENDING_APPROVAL -> new Link("Duyệt kỳ ngay", withId("/approvals", runId));
            case SETTLEMENT_SUBMITTED, SETTLEMENT_STEP_APPROVED, SETTLEMENT_APPROVED, SETTLEMENT_REJECTED ->
                    new Link("Xem kỳ đối soát", withId("/settlement", runId));
            case SETTLEMENT_STATEMENT_READY, SETTLEMENT_STATEMENT_CONFIRMED, SETTLEMENT_STATEMENT_DISPUTED ->
                    new Link("Xem sao kê", withId("/statements", statementId));
            case WALLET_TOPUP, WALLET_TOPUP_FAILED -> new Link("Mở ví", "/wallet");
            case TAP_DENIED_INSUFFICIENT_BALANCE -> topUpLink(payload);
            case TICKET_PURCHASED, TICKET_ACTIVATED, TICKET_CANCELLED -> new Link("Xem vé", "/tickets");
            case RIDE_CHARGED -> new Link("Xem chuyến đi", "/trips");
            case IDENTITY_REVIEWED, IDENTITY_RECEIVED, ENTITLEMENT_REVIEWED, ENTITLEMENT_RECEIVED -> new Link("Xem hồ sơ", "/profile");
            case IDENTITY_SUBMITTED, ENTITLEMENT_SUBMITTED -> new Link("Xem hồ sơ chờ duyệt", "/entitlements/review");
        });
    }

    // A short-balance notice opens the top-up form. The amount is only attached when it is a real top-up (multiple of 1,000).
    private static Link topUpLink(JsonNode payload) {
        Long amount = longOf(payload, "topUpVnd");
        if (amount == null || amount < TopUpSuggestion.MIN_VND || amount > TopUpSuggestion.MAX_VND || amount % TopUpSuggestion.STEP_VND != 0) {
            return new Link("Nạp tiền", "/wallet?tab=topup");
        }
        return new Link("Nạp tiền", "/wallet?tab=topup&amount=" + amount);
    }

    private static Long longOf(JsonNode payload, String key) {
        if (payload == null || !payload.isObject()) {
            return null;
        }
        JsonNode value = payload.get(key);
        if (value == null || !value.isIntegralNumber()) {
            return null;
        }
        return value.longValue();
    }

    private static String withId(String listPath, String id) {
        return id == null ? listPath : listPath + "/" + id;
    }

    // A payload that cannot be read has no ids and no code: the mail then has no button.
    private static JsonNode read(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            return null;
        }
        try {
            return JSON.readTree(payloadJson);
        } catch (IOException e) {
            return null;
        }
    }

    private static String textOf(JsonNode payload, String key) {
        if (payload == null || !payload.isObject()) {
            return null;
        }
        JsonNode value = payload.get(key);
        return value != null && value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
    }

    // Only a UUID text may become a path segment, so a payload cannot inject a path or a query.
    private static String idOf(JsonNode payload, String key) {
        String value = textOf(payload, key);
        return value != null && UUID_TEXT.matcher(value).matches() ? value : null;
    }
}
