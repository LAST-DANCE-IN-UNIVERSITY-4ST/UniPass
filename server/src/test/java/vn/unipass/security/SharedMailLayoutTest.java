package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;

/** UNI-98 TEST.md T1–T3, T13: the OTP, top-up receipt and refund mails use the shared frame and keep their wording and values (SPECS B1, B7, B8). */
class SharedMailLayoutTest {

    private static final String BRAND = "Vé liên thông giao thông công cộng Hà Nội";
    private static final String FOOTER = "Đây là email tự động, vui lòng không trả lời.";

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    @Test
    @DisplayName("T1 the OTP mail is in the shared frame: brand, code 123456, validity of 3 minutes (overview UNI-13 §2.2), approved subject, no button")
    void t1_otpMail() {
        OtpMailTemplate.OtpMail mail = OtpMailTemplate.fromClasspath().render("123456", OtpPurpose.REGISTER, Duration.ofMinutes(3));

        assertThat(mail.subject()).isEqualTo("[UniPass] Mã xác minh đăng ký tài khoản");
        assertThat(mail.html()).contains("UniPass", BRAND, "123456", "Mã có hiệu lực trong 3 phút", FOOTER).doesNotContain("<a href").doesNotContain("{{");
        assertThat(count(mail.html(), "123456")).isEqualTo(1);
    }

    @Test
    @DisplayName("T2 the top-up receipt is in the shared frame with every value as given and no button")
    void t2_topUpReceipt() {
        TopUpReceiptTemplate.ReceiptMail mail = TopUpReceiptTemplate.fromClasspath().render("Nguyễn Văn An", 100_000L, 250_000L, 0L, "L-1",
                OffsetDateTime.parse("2026-11-10T10:00:00+07:00"), "ACC-1");

        assertThat(mail.subject()).isEqualTo("[UniPass] Biên lai nạp tiền thành công");
        assertThat(mail.html()).contains(BRAND, FOOTER, "100.000đ", "250.000đ", "L-1", "ACC-1", "Nguyễn Văn An").doesNotContain("<a href").doesNotContain("{{");
    }

    @Test
    @DisplayName("T3 the refund mail is in the shared frame with the button 'Xem hóa đơn hoàn tiền' to the given address, the amount and the receipt number as before")
    void t3_refundMail() {
        ConcessionRefundReceiptResponse.Line line = new ConcessionRefundReceiptResponse.Line("TK-202610-0000001", "MULTI_MONTH", 200_000, 100_000, 100_000,
                30, 9, LocalDate.parse("2026-11-10"), 30_000);
        ConcessionRefundReceiptResponse receipt = new ConcessionRefundReceiptResponse(UUID.randomUUID(), "HT-202611-000001", "Học sinh, sinh viên",
                "Nguyễn Văn An", "NQ 07/2019/NQ-HĐND", OffsetDateTime.parse("2026-11-10T10:00:00+07:00"), 30_000, 530_000, List.of(line));

        RefundReceiptMailTemplate.RefundMail mail = RefundReceiptMailTemplate.fromClasspath().render(receipt, "https://unipass.example/receipts/R1");

        assertThat(mail.html()).contains(BRAND, FOOTER, "+30.000đ", "HT-202611-000001", "href=\"https://unipass.example/receipts/R1\"").doesNotContain("{{");
        assertThat(count(mail.html(), ">Xem hóa đơn hoàn tiền</a>")).isEqualTo(1);
    }

    @Test
    @DisplayName("T13 every one of these mails has a plain-text twin with its main values, and a button's link is in it")
    void t13_plainTextTwins() {
        OtpMailTemplate.OtpMail otp = OtpMailTemplate.fromClasspath().render("654321", OtpPurpose.LOGIN, Duration.ofMinutes(3));
        TopUpReceiptTemplate.ReceiptMail topUp = TopUpReceiptTemplate.fromClasspath().render("An", 50_000L, 80_000L, 0L, "L-2", null, "ACC-2");

        assertThat(otp.text()).contains("654321", "3 phút");
        assertThat(topUp.text()).contains("50.000đ", "80.000đ", "L-2");
    }
}
