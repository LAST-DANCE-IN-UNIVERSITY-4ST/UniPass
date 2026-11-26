package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.security.NotificationMailTemplate;
import vn.unipass.security.NotificationMailTemplate.NotificationMail;
import vn.unipass.service.calculator.NotificationMailDetails;

/** UNI-98 TEST.md T4–T8, T10, T13, T23–T25, U5, U11: the mail of an ordinary notification (SPECS B1–B4, B7–B9, Q8, Q12, Q13). */
class NotificationMailTemplateTest {

    private static final NotificationMailTemplate TEMPLATE = NotificationMailTemplate.fromClasspath();
    private static final String WEB = "https://unipass.example";
    private static final String RUN = "11111111-2222-3333-4444-555555555555";
    private static final String STATEMENT = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";

    private static String payload(String code, String... pairs) {
        StringBuilder json = new StringBuilder("{\"code\":\"" + code + "\"");
        for (int i = 0; i < pairs.length; i += 2) {
            json.append(",\"").append(pairs[i]).append("\":\"").append(pairs[i + 1]).append("\"");
        }
        return json.append("}").toString();
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    @Test
    @DisplayName("T4 SETTLEMENT_PENDING_APPROVAL: HTML mail, subject [UniPass] <Title>, button 'Duyệt kỳ ngay' to W/approvals/S")
    void t4_pendingApprovalHasTheApprovalButton() {
        NotificationMail mail = TEMPLATE.render("Kỳ CLR-20261001-001 chờ bạn duyệt cấp 1", "Kỳ chờ duyệt.", payload("SETTLEMENT_PENDING_APPROVAL", "settlementRunId", RUN), WEB);

        assertThat(mail.subject()).isEqualTo("[UniPass] Kỳ CLR-20261001-001 chờ bạn duyệt cấp 1");
        assertThat(count(mail.html(), ">Duyệt kỳ ngay</a>")).isEqualTo(1);
        assertThat(mail.html()).contains("href=\"" + WEB + "/approvals/" + RUN + "\"");
    }

    @Test
    @DisplayName("T5 the four other run codes open W/settlement/S, not /approvals (the page the bell opens)")
    void t5_runCodesOpenTheSettlementPage() {
        for (String code : List.of("SETTLEMENT_SUBMITTED", "SETTLEMENT_STEP_APPROVED", "SETTLEMENT_APPROVED", "SETTLEMENT_REJECTED")) {
            NotificationMail mail = TEMPLATE.render("t", "b", payload(code, "settlementRunId", RUN), WEB);

            assertThat(mail.html()).as(code).contains(">Xem kỳ đối soát</a>", "href=\"" + WEB + "/settlement/" + RUN + "\"").doesNotContain("/approvals/");
        }
    }

    @Test
    @DisplayName("T6 statement events: with operatorStatementId the button opens W/statements/O, without it W/statements; READY, CONFIRMED, DISPUTED alike")
    void t6_statementButton() {
        for (String code : List.of("SETTLEMENT_STATEMENT_READY", "SETTLEMENT_STATEMENT_CONFIRMED", "SETTLEMENT_STATEMENT_DISPUTED")) {
            NotificationMail with = TEMPLATE.render("t", "b", payload(code, "settlementRunId", RUN, "operatorStatementId", STATEMENT), WEB);
            NotificationMail without = TEMPLATE.render("t", "b", payload(code, "settlementRunId", RUN), WEB);

            assertThat(with.html()).as(code).contains(">Xem sao kê</a>", "href=\"" + WEB + "/statements/" + STATEMENT + "\"");
            assertThat(without.html()).as(code).contains("href=\"" + WEB + "/statements\"");
        }
    }

    @Test
    @DisplayName("T7 a notification with no known code still uses the shared frame, with no button and no error")
    void t7_noKnownCodeHasNoButton() {
        NotificationMail mail = TEMPLATE.render("Tiêu đề", "Nội dung", "{\"code\":\"NO_SUCH_EVENT\"}", WEB);

        assertThat(mail.subject()).isEqualTo("[UniPass] Tiêu đề");
        assertThat(mail.html()).contains("UniPass", "Nội dung").doesNotContain("<a href").doesNotContain("Nếu nút không mở được");
        assertThat(mail.text()).doesNotContain(WEB);
    }

    @Test
    @DisplayName("T8 RIDE_CHARGED keeps the amount of the Body as it is (metro 2A station 1 to 2 is 8.595đ, CLAUDE.md) and has the button 'Xem chuyến đi'")
    void t8_amountIsKeptAsWritten() {
        NotificationMail mail = TEMPLATE.render("Trừ cước chuyến metro: -8.595đ", "Chuyến metro ga 1 → ga 2 đã trừ 8.595đ từ ví.", payload("RIDE_CHARGED"), WEB);

        assertThat(mail.html()).contains("-8.595đ", "đã trừ 8.595đ từ ví.", "href=\"" + WEB + "/trips\"", ">Xem chuyến đi</a>");
        assertThat(mail.text()).contains("8.595đ");
    }

    @Test
    @DisplayName("T10 markup, ampersand, quotes in Title and Body are escaped; a line break becomes <br>; no script tag remains")
    void t10_escapingAndLineBreaks() {
        NotificationMail mail = TEMPLATE.render("A & B <script>alert(1)</script>", "Dòng 1 \"x\"\nDòng 2 <b>y</b>", payload("WALLET_TOPUP"), WEB);

        assertThat(mail.html()).doesNotContain("<script>").doesNotContain("<b>y</b>");
        assertThat(mail.html()).contains("A &amp; B &lt;script&gt;alert(1)&lt;/script&gt;", "Dòng 1 &quot;x&quot;<br>", "Dòng 2 &lt;b&gt;y&lt;/b&gt;");
    }

    @Test
    @DisplayName("T13 U5 the plain-text mail has the Title, the Body and the link of the button; with no button it has no link")
    void t13_plainTextCarriesTheLink() {
        NotificationMail withButton = TEMPLATE.render("Tiêu đề", "Nội dung", payload("SETTLEMENT_PENDING_APPROVAL", "settlementRunId", RUN), WEB);

        assertThat(withButton.text()).contains("Tiêu đề", "Nội dung", "Duyệt kỳ ngay: " + WEB + "/approvals/" + RUN, "Đây là email tự động");
        assertThat(withButton.subject()).startsWith("[UniPass] ");
    }

    @Test
    @DisplayName("T23 a run mail with detail lines in the payload shows them as a table with the stored figures, and in the plain text; no empty line")
    void t23_runMailHasTheDetailTable() {
        Map<String, Object> base = Map.of("code", "SETTLEMENT_PENDING_APPROVAL", "settlementRunId", RUN);
        Map<String, Object> merged = NotificationMailDetails.create().text("Mã kỳ", "CLR-20261001-001").text("Kỳ đối soát", "01/10/2026 – 31/10/2026")
                .text("Phiên bản", "1").money("Tổng doanh thu", 300_000).money("Trợ giá", 0).money("Phải trả ròng", 300_000).text("Lý do từ chối", "  ")
                .into(base);

        NotificationMail mail = TEMPLATE.render("t", "b", toJson(merged), WEB);

        assertThat(mail.html()).contains("Mã kỳ", "CLR-20261001-001", "Tổng doanh thu", "300.000đ", "Phải trả ròng", "Trợ giá", "0đ");
        assertThat(mail.html()).doesNotContain("Lý do từ chối");
        assertThat(mail.text()).contains("Mã kỳ: CLR-20261001-001", "Tổng doanh thu: 300.000đ", "Phải trả ròng: 300.000đ");
    }

    @Test
    @DisplayName("T24 a statement mail shows the operator, the figures and the deadline lines")
    void t24_statementMailHasTheDetailLines() {
        Map<String, Object> merged = NotificationMailDetails.create().text("Mã sao kê", "CLR-20261001-001-METRO-V1").text("Đơn vị", "Hà Nội Metro")
                .money("Doanh thu gộp", 209_924).money("Trợ giá", 1_000).money("Tiền mặt đã thu", 40_000).money("Khấu trừ", 0).money("Phải trả ròng", 209_924)
                .text("Hạn xác nhận", "10/11/2026 07:00").into(Map.of("code", "SETTLEMENT_STATEMENT_READY", "operatorStatementId", STATEMENT));

        NotificationMail mail = TEMPLATE.render("t", "b", toJson(merged), WEB);

        assertThat(mail.html()).contains("Mã sao kê", "Hà Nội Metro", "209.924đ", "40.000đ", "Hạn xác nhận", "10/11/2026 07:00", "href=\"" + WEB + "/statements/" + STATEMENT + "\"");
    }

    @Test
    @DisplayName("T25 a notification saved before the detail lines existed (no mailDetails) is mailed with the sentence and the button only")
    void t25_oldPayloadHasNoTable() {
        NotificationMail mail = TEMPLATE.render("t", "Nội dung", payload("SETTLEMENT_PENDING_APPROVAL", "settlementRunId", RUN), WEB);

        assertThat(mail.html()).contains("Nội dung", ">Duyệt kỳ ngay</a>").doesNotContain("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:0 0 8px 0");
    }

    @Test
    @DisplayName("U11 detail lines: markup and line breaks escaped; a mailDetails that is not a list is ignored; at most 20 lines; a line without a text value is skipped")
    void u11_detailLinesAreSafe() {
        List<Map<String, Object>> many = new ArrayList<>();
        for (int i = 1; i <= 25; i++) {
            many.add(Map.of("label", "Dòng " + i, "value", "v" + i));
        }
        many.add(0, Map.of("label", "<b>Nhãn</b>", "value", "A & B\nC"));
        many.add(1, Map.of("label", "Số", "value", 5));

        NotificationMail tooMany = TEMPLATE.render("t", "b", toJson(Map.of("code", "WALLET_TOPUP", "mailDetails", many)), WEB);
        NotificationMail notAList = TEMPLATE.render("t", "b", "{\"code\":\"WALLET_TOPUP\",\"mailDetails\":\"oops\"}", WEB);

        assertThat(tooMany.html()).contains("&lt;b&gt;Nhãn&lt;/b&gt;", "A &amp; B<br>C").doesNotContain("<b>Nhãn</b>");
        // At most 20 usable lines (TEST.md U11): the markup line is the first, so lines 1 to 19 follow and line 20 is cut; the line without a text value is skipped.
        assertThat(tooMany.html()).contains("Dòng 19").doesNotContain("Dòng 20").doesNotContain(">Số<");
        assertThat(notAList.html()).doesNotContain("oops");
    }

    private static String toJson(Map<String, Object> map) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(map);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
