package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.security.OtpMailTemplate.OtpMail;

/** UNI-52 TEST.md U1–U6: OTP mail content of .vibe/UNI-52/SPECS.md §1.4, §1.7–§1.11. */
class OtpMailTemplateTest {

    private static final OtpMailTemplate TEMPLATE = OtpMailTemplate.fromClasspath();
    // overview UNI-13 §2.2: the code is valid for 3 minutes (.env.example value).
    private static final Duration THREE_MINUTES = Duration.ofMinutes(3);
    private static final String NOT_REQUESTED =
            "Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi.";

    // Wording table of SPECS §1.10 (Q5): purpose, subject, opening sentence, "not you" sentence.
    static Stream<Arguments> wordingByPurpose() {
        return Stream.of(
                Arguments.of(OtpPurpose.REGISTER,
                        "[UniPass] Mã xác minh đăng ký tài khoản",
                        "Cảm ơn bạn đã đăng ký UniPass. Nhập mã dưới đây để xác minh địa chỉ email.",
                        NOT_REQUESTED),
                Arguments.of(OtpPurpose.LOGIN,
                        "[UniPass] Mã xác thực đăng nhập",
                        "Có yêu cầu đăng nhập vào tài khoản nhân viên UniPass của bạn. Nhập mã dưới đây để hoàn tất.",
                        "Nếu không phải bạn đăng nhập, mật khẩu của bạn có thể đã bị lộ — hãy đổi mật khẩu ngay."),
                Arguments.of(OtpPurpose.RESET_PASSWORD,
                        "[UniPass] Mã đặt lại mật khẩu",
                        "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản UniPass của bạn. Nhập mã dưới đây để tiếp tục.",
                        NOT_REQUESTED));
    }

    @ParameterizedTest(name = "U1 {0}")
    @MethodSource("wordingByPurpose")
    @DisplayName("U1 subject is the approved one for each purpose")
    void u1_subjectByPurpose(OtpPurpose purpose, String subject, String intro, String notYou) {
        OtpMail mail = TEMPLATE.render("123456", purpose, THREE_MINUTES);

        assertThat(mail.subject()).isEqualTo(subject); // SPECS §1.10
    }

    @ParameterizedTest(name = "U2 {0}")
    @MethodSource("wordingByPurpose")
    @DisplayName("U2 HTML and plain text carry the opening and 'not you' sentences of the purpose")
    void u2_sentencesByPurpose(OtpPurpose purpose, String subject, String intro, String notYou) {
        OtpMail mail = TEMPLATE.render("123456", purpose, THREE_MINUTES);

        assertThat(mail.html()).contains(intro, notYou); // SPECS §1.10
        assertThat(mail.text()).contains(intro, notYou);
    }

    @Test
    @DisplayName("U3 HTML and plain text carry the 6-digit code and the 3-minute validity sentence")
    void u3_codeAndValidityInBothBodies() {
        OtpMail mail = TEMPLATE.render("123456", OtpPurpose.LOGIN, THREE_MINUTES);

        String validity = "Mã có hiệu lực trong 3 phút và chỉ dùng được một lần."; // SPECS §1.9, overview UNI-13 §2.2
        assertThat(mail.html()).contains("123456", validity); // SPECS §1.2
        assertThat(mail.text()).contains("123456", validity);
    }

    @Test
    @DisplayName("U4 validity follows the configured duration, not a fixed 3 minutes")
    void u4_validityFromConfiguration() {
        OtpMail mail = TEMPLATE.render("123456", OtpPurpose.REGISTER, Duration.ofMinutes(5));

        assertThat(mail.html()).contains("trong 5 phút").doesNotContain("trong 3 phút"); // SPECS §1.4
        assertThat(mail.text()).contains("trong 5 phút").doesNotContain("trong 3 phút");
    }

    @Test
    @DisplayName("U5 values are HTML-escaped in the HTML body and left as is in the plain text")
    void u5_valuesEscapedInHtml() {
        OtpMail mail = TEMPLATE.render("<b>&\"", OtpPurpose.LOGIN, THREE_MINUTES);

        assertThat(mail.html()).contains("&lt;b&gt;&amp;&quot;").doesNotContain("<b>&\""); // SPECS §1.7
        assertThat(mail.text()).contains("<b>&\"");
    }

    @Test
    @DisplayName("U6 HTML has the approved greeting, header, warning and footer, no placeholder left, no image")
    void u6_fixedLayoutLines() {
        OtpMail mail = TEMPLATE.render("123456", OtpPurpose.REGISTER, THREE_MINUTES);

        assertThat(mail.html()).contains( // SPECS §1.8, §1.9
                "Xin chào,",
                "UniPass",
                "Vé liên thông giao thông công cộng Hà Nội",
                "Không chia sẻ mã này với bất kỳ ai, kể cả nhân viên UniPass.",
                "Đây là email tự động, vui lòng không trả lời.",
                "© 2026 UniPass");
        assertThat(mail.html()).doesNotContain("{{", "<img");
    }
}
