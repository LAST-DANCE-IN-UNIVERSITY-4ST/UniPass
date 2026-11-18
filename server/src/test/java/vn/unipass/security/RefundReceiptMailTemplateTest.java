package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.security.RefundReceiptMailTemplate.RefundMail;

/** UNI-90 TEST.md TR-13: the refund bill mail is HTML with a button to the bill, escapes what it prints and has a plain-text twin. */
class RefundReceiptMailTemplateTest {

    private static ConcessionRefundReceiptResponse receipt(String holder) {
        ConcessionRefundReceiptResponse.Line line = new ConcessionRefundReceiptResponse.Line("TK-202610-0000001", "MULTI_MONTH", 200_000,
                100_000, 100_000, 30, 9, LocalDate.parse("2026-11-10"), 30_000);
        return new ConcessionRefundReceiptResponse(UUID.randomUUID(), "HT-202611-000001", "Học sinh, sinh viên", holder, "NQ 07/2019/NQ-HĐND",
                OffsetDateTime.parse("2026-11-10T10:00:00+07:00"), 30_000, 530_000, List.of(line));
    }

    @Test
    @DisplayName("TR-13 the HTML carries the amount 30,000, the receipt number, the group name in Vietnamese and the link to the bill")
    void htmlCarriesTheFactsAndTheLink() {
        RefundMail mail = RefundReceiptMailTemplate.fromClasspath().render(receipt("Nguyễn Văn An"), "http://localhost:3000/receipts/abc");

        assertThat(mail.subject()).contains("30.000đ").contains("HT-202611-000001");
        assertThat(mail.html()).contains("+30.000đ").contains("HT-202611-000001").contains("Học sinh, sinh viên")
                .contains("href=\"http://localhost:3000/receipts/abc\"").contains("TK-202610-0000001").contains("9/30 ngày");
        assertThat(mail.html()).doesNotContain("{{");
    }

    @Test
    @DisplayName("TR-13 a name with markup is escaped in the HTML and the plain text names the formula and the link")
    void escapesAndHasATextTwin() {
        RefundMail mail = RefundReceiptMailTemplate.fromClasspath().render(receipt("<b>An</b>"), "http://localhost:3000/receipts/abc");

        assertThat(mail.html()).doesNotContain("<b>An</b>").contains("&lt;b&gt;An&lt;/b&gt;");
        assertThat(mail.text()).contains("làm tròn xuống").contains("http://localhost:3000/receipts/abc");
    }
}
