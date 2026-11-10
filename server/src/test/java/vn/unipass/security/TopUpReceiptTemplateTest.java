package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TopUpReceiptTemplateTest {

    private final TopUpReceiptTemplate template = TopUpReceiptTemplate.fromClasspath();

    @Test
    @DisplayName("the receipt names the posted amount and the new balance, and does not add them together")
    void postedAmountAndBalanceStaySeparate() {
        TopUpReceiptTemplate.ReceiptMail mail = template.render(
                "Nguyễn Văn A", 50_000L, 150_000L, 0L, "1042",
                OffsetDateTime.of(2026, 11, 7, 7, 5, 1, 0, ZoneOffset.UTC),
                "7296b638-0142-4b7b-a6bb-5aa757808df6");

        assertThat(mail.subject()).isEqualTo("[UniPass] Biên lai nạp tiền thành công");
        assertThat(mail.text()).contains(
                "Số tiền: 50.000đ",
                "Số dư sau giao dịch: 150.000đ",
                "Đang tạm giữ: 0đ",
                "Mã giao dịch: 1042",
                "14:05:01 07/11/2026",
                "Người chuyển: Nguyễn Văn A",
                "Phí giao dịch: Miễn phí",
                "Nội dung: Nạp tiền vào ví điện tử UniPass",
                "Kênh giao dịch: Ứng dụng UniPass");
        assertThat(mail.text()).doesNotContain("200.000");
        assertThat(mail.html()).contains("50.000đ", "150.000đ", "Miễn phí", "1042");
        assertThat(mail.html()).doesNotContain("200.000");
    }

    @Test
    @DisplayName("a name with markup is escaped, and a missing hold is not shown as zero")
    void escapesNameAndLeavesAMissingHoldBlank() {
        TopUpReceiptTemplate.ReceiptMail mail = template.render(
                "A & B <script>", 10_000L, 10_000L, null, null, null, null);

        assertThat(mail.html()).contains("A &amp; B &lt;script&gt;");
        assertThat(mail.html()).doesNotContain("<script>");
        assertThat(mail.text()).contains("Người chuyển: A & B <script>", "Đang tạm giữ: —", "Mã giao dịch: —");
    }

    @Test
    @DisplayName("a blank payer name becomes the passenger label")
    void blankPayerBecomesPassenger() {
        TopUpReceiptTemplate.ReceiptMail mail = template.render("  ", 10_000L, 10_000L, 0L, "9", null, "acc");

        assertThat(mail.text()).contains("Người chuyển: Hành khách");
    }
}
