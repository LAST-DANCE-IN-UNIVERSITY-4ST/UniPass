package vn.unipass.security;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Builds the top-up receipt mail from mail/topup-receipt.html. No Spring and no clock of its own:
 * the paid-at instant is the balance time the top-up already stored.
 */
public final class TopUpReceiptTemplate {

    static final String SUBJECT = "[UniPass] Biên lai nạp tiền thành công";
    static final String TRANSACTION_TYPE = "Nạp tiền vào ví";
    static final String CONTENT = "Nạp tiền vào ví điện tử UniPass";
    static final String FEE = "Miễn phí";
    static final String CHANNEL = "Ứng dụng UniPass";
    static final String PAYER_UNKNOWN = "Hành khách";

    private static final String RESOURCE = "/mail/topup-receipt.html";
    private static final ZoneId HANOI = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter PAID_AT =
            DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy").withZone(HANOI);

    public record ReceiptMail(String subject, String html, String text) {}

    private final MailLayout layout;
    private final String html;

    private TopUpReceiptTemplate(MailLayout layout, String html) {
        this.layout = layout;
        this.html = html;
    }

    public static TopUpReceiptTemplate fromClasspath() {
        try (InputStream in = TopUpReceiptTemplate.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Mail template not found on the classpath: " + RESOURCE);
            }
            return new TopUpReceiptTemplate(MailLayout.fromClasspath(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read mail template " + RESOURCE, e);
        }
    }

    public ReceiptMail render(String payerName, long amountVnd, long balanceVnd, Long openHoldVnd,
            String transactionCode, OffsetDateTime paidAt, String accountId) {
        String payer = blank(payerName) ? PAYER_UNKNOWN : payerName.strip();
        String amount = vnd(amountVnd);
        String balance = vnd(balanceVnd);
        String openHold = openHoldVnd == null ? "—" : vnd(openHoldVnd);
        String code = blank(transactionCode) ? "—" : transactionCode.strip();
        String when = paidAt == null ? "—" : PAID_AT.format(paidAt.toInstant());
        String account = blank(accountId) ? "—" : accountId.strip();
        String content = html
                .replace("{{amount}}", escape(amount))
                .replace("{{paidAt}}", escape(when))
                .replace("{{code}}", escape(code))
                .replace("{{type}}", escape(TRANSACTION_TYPE))
                .replace("{{payer}}", escape(payer))
                .replace("{{account}}", escape(account))
                .replace("{{content}}", escape(CONTENT))
                .replace("{{fee}}", escape(FEE))
                .replace("{{channel}}", escape(CHANNEL))
                .replace("{{balance}}", escape(balance))
                .replace("{{openHold}}", escape(openHold));
        String body = layout.wrap(new MailLayout.Page(SUBJECT, "Nạp " + amount + " vào ví UniPass thành công", content, null));
        return new ReceiptMail(SUBJECT, body, plain(payer, amount, balance, openHold, code, when, account));
    }

    public static String vnd(long amount) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount) + "đ";
    }

    private static String plain(String payer, String amount, String balance, String openHold, String code,
            String when, String account) {
        return "UniPass — Vé liên thông giao thông công cộng Hà Nội\n\n"
                + "Giao dịch thành công\n"
                + "Số tiền: " + amount + "\n"
                + "Thời gian: " + when + "\n\n"
                + "Mã giao dịch: " + code + "\n"
                + "Loại giao dịch: " + TRANSACTION_TYPE + "\n"
                + "Người chuyển: " + payer + "\n"
                + "Tài khoản ví: " + account + "\n"
                + "Nội dung: " + CONTENT + "\n"
                + "Phí giao dịch: " + FEE + "\n"
                + "Kênh giao dịch: " + CHANNEL + "\n"
                + "Số dư sau giao dịch: " + balance + "\n"
                + "Đang tạm giữ: " + openHold + "\n\n"
                + "Đây là email tự động, vui lòng không trả lời.\n"
                + "© 2026 UniPass\n";
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String escape(String value) {
        return MailHtml.escape(value);
    }
}
