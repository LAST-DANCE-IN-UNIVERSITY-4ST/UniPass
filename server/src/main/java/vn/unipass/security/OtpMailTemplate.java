package vn.unipass.security;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import vn.unipass.domain.auth.OtpPurpose;

/**
 * Builds the OTP mail (subject, HTML body, plain-text body) from the classpath template mail/otp.html.
 * No Spring, no log, no clock. Source: .vibe/UNI-52/SPECS.md §1.7–§1.11, srs-01 UP-IAM-16.
 */
public final class OtpMailTemplate {

    private static final String RESOURCE = "/mail/otp.html";
    private static final String NOT_REQUESTED =
            "Nếu bạn không yêu cầu, hãy bỏ qua email này; tài khoản của bạn không thay đổi.";

    public record OtpMail(String subject, String html, String text) {}

    private record Wording(String subject, String intro, String notYou) {}

    private final String html;

    private OtpMailTemplate(String html) {
        this.html = html;
    }

    // Reads the HTML template once, when the mail adapter is created; a missing file stops the server (SPECS §1.7).
    public static OtpMailTemplate fromClasspath() {
        try (InputStream in = OtpMailTemplate.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Mail template not found on the classpath: " + RESOURCE);
            }
            return new OtpMailTemplate(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read mail template " + RESOURCE, e);
        }
    }

    // Fills the mail for one code: wording by purpose, validity in minutes from .env (SPECS §1.4, §1.10).
    public OtpMail render(String code, OtpPurpose purpose, Duration ttl) {
        Wording wording = wordingOf(purpose);
        String minutes = String.valueOf(ttl.toMinutes());
        String body = html
                .replace("{{subject}}", escapeHtml(wording.subject()))
                .replace("{{intro}}", escapeHtml(wording.intro()))
                .replace("{{code}}", escapeHtml(code))
                .replace("{{ttlMinutes}}", escapeHtml(minutes))
                .replace("{{notYou}}", escapeHtml(wording.notYou()));
        return new OtpMail(wording.subject(), body, plainText(wording, code, minutes));
    }

    // Subject, opening and "not you" sentences approved for each purpose (SPECS §1.10, Q5).
    private static Wording wordingOf(OtpPurpose purpose) {
        return switch (purpose) {
            case REGISTER -> new Wording(
                    "[UniPass] Mã xác minh đăng ký tài khoản",
                    "Cảm ơn bạn đã đăng ký UniPass. Nhập mã dưới đây để xác minh địa chỉ email.",
                    NOT_REQUESTED);
            case LOGIN -> new Wording(
                    "[UniPass] Mã xác thực đăng nhập",
                    "Có yêu cầu đăng nhập vào tài khoản nhân viên UniPass của bạn. Nhập mã dưới đây để hoàn tất.",
                    "Nếu không phải bạn đăng nhập, mật khẩu của bạn có thể đã bị lộ — hãy đổi mật khẩu ngay.");
            case RESET_PASSWORD -> new Wording(
                    "[UniPass] Mã đặt lại mật khẩu",
                    "Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản UniPass của bạn. Nhập mã dưới đây để tiếp tục.",
                    NOT_REQUESTED);
        };
    }

    // Plain-text alternative with the same lines as the HTML body, for clients that do not show HTML (SPECS §1.7).
    private static String plainText(Wording wording, String code, String minutes) {
        return "Xin chào,\n\n"
                + wording.intro() + "\n\n"
                + "Mã xác thực: " + code + "\n"
                + "Mã có hiệu lực trong " + minutes + " phút và chỉ dùng được một lần.\n\n"
                + "Không chia sẻ mã này với bất kỳ ai, kể cả nhân viên UniPass.\n\n"
                + wording.notYou() + "\n\n"
                + "--\n"
                + "Đây là email tự động, vui lòng không trả lời.\n"
                + "© 2026 UniPass\n";
    }

    // Escapes the five HTML-special characters before a value enters the template (SPECS §1.7).
    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
