package vn.unipass.security;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.service.calculator.NotificationFormats;

/**
 * Builds the refund bill mail from mail/refund-receipt.html. No Spring and no clock of its own.
 * Source: .vibe/UNI-90/SPECS.md 4b R8 (professional HTML mail with a button to the bill).
 */
public final class RefundReceiptMailTemplate {

    static final String SUBJECT_PREFIX = "[UniPass] Hoàn tiền chênh lệch vé tháng: ";
    private static final String RESOURCE = "/mail/refund-receipt.html";
    private static final String BUTTON_LABEL = "Xem hóa đơn hoàn tiền";
    private static final String HOLDER_UNKNOWN = "Hành khách";

    /** The mail to send: subject, HTML body and the plain-text body for readers without HTML. */
    public record RefundMail(String subject, String html, String text) {}

    private final MailLayout layout;
    private final String html;

    private RefundReceiptMailTemplate(MailLayout layout, String html) {
        this.layout = layout;
        this.html = html;
    }

    /** Loads the HTML file from the classpath. */
    public static RefundReceiptMailTemplate fromClasspath() {
        try (InputStream in = RefundReceiptMailTemplate.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Mail template not found on the classpath: " + RESOURCE);
            }
            return new RefundReceiptMailTemplate(MailLayout.fromClasspath(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read mail template " + RESOURCE, e);
        }
    }

    /** Fills the template; {@code link} is the page of the bill, built by the caller from the web origin. */
    public RefundMail render(ConcessionRefundReceiptResponse receipt, String link) {
        String holder = blank(receipt.holderName()) ? HOLDER_UNKNOWN : receipt.holderName().strip();
        String total = TopUpReceiptTemplate.vnd(receipt.totalRefundVnd());
        String balance = TopUpReceiptTemplate.vnd(receipt.balanceAfterVnd());
        String when = NotificationFormats.dateTime(receipt.approvedAt());
        String subject = SUBJECT_PREFIX + total + " (hóa đơn " + receipt.receiptNo() + ")";
        StringBuilder rows = new StringBuilder();
        StringBuilder plainLines = new StringBuilder();
        for (ConcessionRefundReceiptResponse.Line line : receipt.lines()) {
            rows.append("<tr><td style=\"padding:8px 10px; border-top:1px solid #eef3f1;\">").append(escape(line.ticketNo()))
                    .append("<br><span style=\"color:#718582;\">").append(escape(line.productCode())).append("</span></td>")
                    .append(cell(TopUpReceiptTemplate.vnd(line.standardPriceVnd())))
                    .append(cell(TopUpReceiptTemplate.vnd(line.concessionPriceVnd())))
                    .append(cell(line.refundDays() + "/" + line.validityDays() + " ngày"))
                    .append("<td align=\"right\" style=\"padding:8px 10px; border-top:1px solid #eef3f1; font-weight:700;\">")
                    .append(escape(TopUpReceiptTemplate.vnd(line.refundVnd()))).append("</td></tr>");
            plainLines.append("- ").append(line.ticketNo()).append(" (").append(line.productCode()).append("): giá trước ")
                    .append(TopUpReceiptTemplate.vnd(line.standardPriceVnd())).append(", giá miễn giảm ")
                    .append(TopUpReceiptTemplate.vnd(line.concessionPriceVnd())).append(", hoàn ")
                    .append(TopUpReceiptTemplate.vnd(line.refundVnd())).append(" cho ").append(line.refundDays()).append("/")
                    .append(line.validityDays()).append(" ngày\n");
        }
        String content = html
                .replace("{{total}}", escape(total))
                .replace("{{approvedAt}}", escape(when))
                .replace("{{holder}}", escape(holder))
                .replace("{{entitlement}}", escape(receipt.entitlementName()))
                .replace("{{receiptNo}}", escape(receipt.receiptNo()))
                .replace("{{legalBasis}}", escape(blank(receipt.legalBasis()) ? "—" : receipt.legalBasis()))
                .replace("{{balance}}", escape(balance))
                .replace("{{lines}}", rows.toString());
        String body = layout.wrap(new MailLayout.Page(subject, "Hoàn " + total + " vào ví UniPass, hóa đơn " + receipt.receiptNo(),
                content, new MailLayout.Action(BUTTON_LABEL, link)));
        String text = "UniPass — Vé liên thông giao thông công cộng Hà Nội\n\n"
                + "Hoàn tiền chênh lệch vé tháng: +" + total + "\n"
                + "Xin chào " + holder + ", hồ sơ miễn giảm " + receipt.entitlementName() + " của bạn đã được duyệt lúc " + when + ".\n"
                + "Số hóa đơn: " + receipt.receiptNo() + "\n"
                + "Số dư ví sau hoàn tiền: " + balance + "\n\n"
                + plainLines + "\n"
                + "Cách tính: chênh lệch giá × số ngày còn lại từ ngày duyệt ÷ tổng số ngày của vé, làm tròn xuống đến đồng.\n"
                + "Xem hóa đơn: " + link + "\n\n"
                + "Đây là email tự động, vui lòng không trả lời.\n© 2026 UniPass\n";
        return new RefundMail(subject, body, text);
    }

    private static String cell(String value) {
        return "<td align=\"right\" style=\"padding:8px 10px; border-top:1px solid #eef3f1;\">" + escape(value) + "</td>";
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String escape(String value) {
        return MailHtml.escape(value);
    }
}
