package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.calculator.NotificationDeepLink;
import vn.unipass.service.calculator.NotificationDeepLink.Link;

/** UNI-98 TEST.md U6, T6, T20: the button of each notification code and the page it opens (SPECS section 5 table, Q4 A, Q11). */
class NotificationDeepLinkTest {

    private static final String RUN = "11111111-2222-3333-4444-555555555555";
    private static final String STATEMENT = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
    private static final String RECEIPT = "99999999-8888-7777-6666-555555555555";

    private static String payload(NotificationTemplateCode code, String... pairs) {
        StringBuilder json = new StringBuilder("{\"code\":\"" + code.name() + "\"");
        for (int i = 0; i < pairs.length; i += 2) {
            json.append(",\"").append(pairs[i]).append("\":\"").append(pairs[i + 1]).append("\"");
        }
        return json.append("}").toString();
    }

    // Table of SPECS section 5 (button table), one row for each code and each shape of payload.
    static Stream<Arguments> table() {
        return Stream.of(
                Arguments.of("PENDING_APPROVAL with run", payload(NotificationTemplateCode.SETTLEMENT_PENDING_APPROVAL, "settlementRunId", RUN), "Duyệt kỳ ngay", "/approvals/" + RUN),
                Arguments.of("PENDING_APPROVAL no run", payload(NotificationTemplateCode.SETTLEMENT_PENDING_APPROVAL), "Duyệt kỳ ngay", "/approvals"),
                Arguments.of("SUBMITTED", payload(NotificationTemplateCode.SETTLEMENT_SUBMITTED, "settlementRunId", RUN), "Xem kỳ đối soát", "/settlement/" + RUN),
                Arguments.of("STEP_APPROVED", payload(NotificationTemplateCode.SETTLEMENT_STEP_APPROVED, "settlementRunId", RUN), "Xem kỳ đối soát", "/settlement/" + RUN),
                Arguments.of("APPROVED", payload(NotificationTemplateCode.SETTLEMENT_APPROVED, "settlementRunId", RUN), "Xem kỳ đối soát", "/settlement/" + RUN),
                Arguments.of("REJECTED", payload(NotificationTemplateCode.SETTLEMENT_REJECTED, "settlementRunId", RUN), "Xem kỳ đối soát", "/settlement/" + RUN),
                Arguments.of("REJECTED no run", payload(NotificationTemplateCode.SETTLEMENT_REJECTED), "Xem kỳ đối soát", "/settlement"),
                Arguments.of("STATEMENT_READY with statement", payload(NotificationTemplateCode.SETTLEMENT_STATEMENT_READY, "settlementRunId", RUN, "operatorStatementId", STATEMENT), "Xem sao kê", "/statements/" + STATEMENT),
                Arguments.of("STATEMENT_READY without statement", payload(NotificationTemplateCode.SETTLEMENT_STATEMENT_READY, "settlementRunId", RUN), "Xem sao kê", "/statements"),
                Arguments.of("STATEMENT_CONFIRMED", payload(NotificationTemplateCode.SETTLEMENT_STATEMENT_CONFIRMED, "operatorStatementId", STATEMENT), "Xem sao kê", "/statements/" + STATEMENT),
                Arguments.of("STATEMENT_DISPUTED", payload(NotificationTemplateCode.SETTLEMENT_STATEMENT_DISPUTED, "operatorStatementId", STATEMENT), "Xem sao kê", "/statements/" + STATEMENT),
                Arguments.of("WALLET_TOPUP", payload(NotificationTemplateCode.WALLET_TOPUP), "Mở ví", "/wallet"),
                Arguments.of("WALLET_TOPUP_FAILED", payload(NotificationTemplateCode.WALLET_TOPUP_FAILED), "Mở ví", "/wallet"),
                Arguments.of("TAP_DENIED", payload(NotificationTemplateCode.TAP_DENIED_INSUFFICIENT_BALANCE), "Mở ví", "/wallet"),
                Arguments.of("TICKET_PURCHASED", payload(NotificationTemplateCode.TICKET_PURCHASED), "Xem vé", "/tickets"),
                Arguments.of("TICKET_ACTIVATED", payload(NotificationTemplateCode.TICKET_ACTIVATED), "Xem vé", "/tickets"),
                Arguments.of("TICKET_CANCELLED", payload(NotificationTemplateCode.TICKET_CANCELLED), "Xem vé", "/tickets"),
                Arguments.of("REFUND with receipt", payload(NotificationTemplateCode.TICKET_CONCESSION_REFUND, "refundReceiptId", RECEIPT), "Xem hóa đơn hoàn tiền", "/receipts/" + RECEIPT),
                Arguments.of("REFUND without receipt", payload(NotificationTemplateCode.TICKET_CONCESSION_REFUND), "Xem vé", "/tickets"),
                Arguments.of("RIDE_CHARGED", payload(NotificationTemplateCode.RIDE_CHARGED), "Xem chuyến đi", "/trips"),
                Arguments.of("IDENTITY_REVIEWED", payload(NotificationTemplateCode.IDENTITY_REVIEWED), "Xem hồ sơ", "/profile"),
                Arguments.of("IDENTITY_RECEIVED", payload(NotificationTemplateCode.IDENTITY_RECEIVED), "Xem hồ sơ", "/profile"),
                Arguments.of("ENTITLEMENT_REVIEWED", payload(NotificationTemplateCode.ENTITLEMENT_REVIEWED), "Xem hồ sơ", "/profile"),
                Arguments.of("ENTITLEMENT_RECEIVED", payload(NotificationTemplateCode.ENTITLEMENT_RECEIVED), "Xem hồ sơ", "/profile"),
                Arguments.of("IDENTITY_SUBMITTED", payload(NotificationTemplateCode.IDENTITY_SUBMITTED), "Xem hồ sơ chờ duyệt", "/entitlements/review"),
                Arguments.of("ENTITLEMENT_SUBMITTED", payload(NotificationTemplateCode.ENTITLEMENT_SUBMITTED), "Xem hồ sơ chờ duyệt", "/entitlements/review"));
    }

    @ParameterizedTest(name = "U6 {0}")
    @MethodSource("table")
    @DisplayName("U6 the label and the page of each code are those of the table of SPECS section 5")
    void u6_labelAndPath(String name, String payloadJson, String label, String path) {
        Optional<Link> link = NotificationDeepLink.of(payloadJson);

        assertThat(link).contains(new Link(label, path));
    }

    @Test
    @DisplayName("U6 every notification code has a button (none is left without one by mistake)")
    void u6_everyCodeHasAButton() {
        for (NotificationTemplateCode code : NotificationTemplateCode.values()) {
            assertThat(NotificationDeepLink.of(payload(code))).as(code.name()).isPresent();
        }
    }

    @ParameterizedTest(name = "U6 id not a UUID: {0}")
    @MethodSource("badIds")
    @DisplayName("U6 an id that is not a UUID is never put in a path; the button falls back to the list page")
    void u6_badIdFallsBackToTheList(String badId) {
        String json = "{\"code\":\"SETTLEMENT_PENDING_APPROVAL\",\"settlementRunId\":\"" + badId + "\"}";

        assertThat(NotificationDeepLink.of(json)).contains(new Link("Duyệt kỳ ngay", "/approvals"));
    }

    static Stream<String> badIds() {
        return Stream.of("../x", "1/../../admin", "abc", RUN + "/extra", RUN + "?next=//evil", "");
    }

    @ParameterizedTest(name = "U6 unusable payload: {0}")
    @MethodSource("unusablePayloads")
    @DisplayName("U6 an unknown code, a broken JSON, no code or no payload gives no button and no error")
    void u6_unusablePayloadGivesNoButton(String json) {
        assertThat(NotificationDeepLink.of(json)).isEmpty();
    }

    static Stream<String> unusablePayloads() {
        return Stream.of("{\"code\":\"NO_SUCH_EVENT\"}", "{\"settlementRunId\":\"" + RUN + "\"}", "not json", "[1,2]", "", "{}");
    }

    @Test
    @DisplayName("U6 a null payload gives no button")
    void u6_nullPayload() {
        assertThat(NotificationDeepLink.of(null)).isEmpty();
    }
}
