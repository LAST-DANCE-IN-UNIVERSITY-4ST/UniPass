package vn.unipass.security;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The one frame every UniPass mail is wrapped in (header, content, optional action button, footer), read from the
 * classpath file mail/layout.html. No Spring, no log, no clock. Source: .vibe/UNI-98/SPECS.md B1–B4, Q6 A, Q7.
 */
public final class MailLayout {

    private static final String RESOURCE = "/mail/layout.html";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(subject|preheader|button|content)}}");

    /** The button of a mail: its label and the absolute http(s) address it opens. */
    public record Action(String label, String url) {}

    /** One mail to frame: text values are escaped, {@code contentHtml} is trusted HTML the caller already escaped. */
    public record Page(String subject, String preheader, String contentHtml, Action action) {}

    private final String html;

    private MailLayout(String html) {
        this.html = html;
    }

    // Reads the frame once, when a template is created; a missing file stops the server (as OtpMailTemplate did).
    public static MailLayout fromClasspath() {
        try (InputStream in = MailLayout.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Mail template not found on the classpath: " + RESOURCE);
            }
            return new MailLayout(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read mail template " + RESOURCE, e);
        }
    }

    // Puts the content into the frame and adds the button with a copy-the-link line when the page has an action (SPECS B3, B4).
    public String wrap(Page page) {
        Map<String, String> values = Map.of(
                "subject", MailHtml.escape(page.subject()),
                "preheader", MailHtml.escape(page.preheader()),
                "button", buttonOf(page.action()),
                "content", page.contentHtml());
        // One pass over the frame, so a value that itself contains {{name}} is never filled a second time.
        Matcher matcher = PLACEHOLDER.matcher(html);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(result, Matcher.quoteReplacement(values.get(matcher.group(1))));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    // Only a web address may open from a button; anything else is a defect, not a link (SPECS Q2: http(s) only).
    private static String buttonOf(Action action) {
        if (action == null) {
            return "";
        }
        if (!action.url().startsWith("https://") && !action.url().startsWith("http://")) {
            throw new IllegalArgumentException("A mail button opens only an http(s) address");
        }
        String label = MailHtml.escape(action.label());
        String url = MailHtml.escape(action.url());
        return "        <tr>\n"
                + "          <td align=\"center\" style=\"padding:16px 32px 8px 32px;\">\n"
                + "            <table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">\n"
                + "              <tr>\n"
                + "                <td align=\"center\" bgcolor=\"#006b45\" style=\"background-color:#006b45; border-radius:6px;\">\n"
                + "                  <a href=\"" + url + "\" target=\"_blank\" style=\"display:inline-block; min-height:20px; padding:14px 32px;"
                + " font-family:'Segoe UI', Arial, Helvetica, sans-serif; font-size:15px; font-weight:700; line-height:20px;"
                + " color:#ffffff; text-decoration:none; border-radius:6px;\">" + label + "</a>\n"
                + "                </td>\n"
                + "              </tr>\n"
                + "            </table>\n"
                + "          </td>\n"
                + "        </tr>\n"
                + "        <tr>\n"
                + "          <td style=\"padding:8px 32px 24px 32px; font-size:12px; line-height:18px; color:#718582; text-align:center;"
                + " word-break:break-all;\">Nếu nút không mở được, sao chép liên kết này vào trình duyệt:<br>"
                + "<a href=\"" + url + "\" style=\"color:#006b45;\">" + url + "</a></td>\n"
                + "        </tr>\n";
    }
}
