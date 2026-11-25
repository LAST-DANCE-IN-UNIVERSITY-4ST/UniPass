package vn.unipass.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vn.unipass.service.calculator.NotificationDeepLink;
import vn.unipass.service.calculator.NotificationMailDetails;

/**
 * Builds the mail of an ordinary notification: the stored Title and Body in the shared frame, a table of the detail lines the
 * publisher stored in the payload (settlement and statement events), and a button to the page where the person acts when the
 * event has one. The wording of Title and Body is never changed.
 * No Spring, no log, no clock. Source: .vibe/UNI-98/SPECS.md B1–B4, B7–B9, Q1 A, Q8, Q12 A, Q13.
 */
public final class NotificationMailTemplate {

    static final String SUBJECT_PREFIX = "[UniPass] ";
    private static final String RESOURCE = "/mail/notification.html";
    private static final int PREHEADER_MAX = 110;
    private static final int DETAILS_MAX_LINES = 20;
    private static final int DETAIL_TEXT_MAX = 400;
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(title|body|details)}}");

    /** The mail to send: subject, HTML body and the plain-text body for readers without HTML. */
    public record NotificationMail(String subject, String html, String text) {}

    private final MailLayout layout;
    private final String bodyHtml;

    private NotificationMailTemplate(MailLayout layout, String bodyHtml) {
        this.layout = layout;
        this.bodyHtml = bodyHtml;
    }

    // Reads the frame and the notification body once, when the sender is created; a missing file stops the server.
    public static NotificationMailTemplate fromClasspath() {
        try (InputStream in = NotificationMailTemplate.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Mail template not found on the classpath: " + RESOURCE);
            }
            return new NotificationMailTemplate(MailLayout.fromClasspath(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read mail template " + RESOURCE, e);
        }
    }

    /** Fills the mail; {@code webBaseUrl} is the web address without a trailing slash (MailProperties.webBaseUrl). */
    public NotificationMail render(String title, String body, String payloadJson, String webBaseUrl) {
        String subject = SUBJECT_PREFIX + title;
        Optional<NotificationDeepLink.Link> link = NotificationDeepLink.of(payloadJson);
        MailLayout.Action action = link.map(value -> new MailLayout.Action(value.label(), webBaseUrl + value.path())).orElse(null);
        List<String[]> details = detailsOf(payloadJson);
        String content = fill(Map.of("title", MailHtml.escape(title),
                "body", MailHtml.escape(body).replace("\r\n", "\n").replace("\n", "<br>\n"),
                "details", detailsTable(details)));
        String html = layout.wrap(new MailLayout.Page(subject, preheaderOf(title, body), content, action));
        return new NotificationMail(subject, html, plainText(title, body, details, action));
    }

    // One pass, so a Title or Body that itself contains a placeholder name is not filled again.
    private String fill(Map<String, String> values) {
        Matcher matcher = PLACEHOLDER.matcher(bodyHtml);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(result, Matcher.quoteReplacement(values.get(matcher.group(1))));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    // The label and value lines the publisher stored in the payload; a missing or unreadable list gives none (SPECS Q12 A).
    private static List<String[]> detailsOf(String payloadJson) {
        List<String[]> lines = new ArrayList<>();
        if (payloadJson == null || payloadJson.isBlank()) {
            return lines;
        }
        try {
            JsonNode payload = JSON.readTree(payloadJson);
            JsonNode list = payload == null ? null : payload.get(NotificationMailDetails.PAYLOAD_KEY);
            if (list == null || !list.isArray()) {
                return lines;
            }
            for (JsonNode line : list) {
                JsonNode label = line.get(NotificationMailDetails.LABEL);
                JsonNode value = line.get(NotificationMailDetails.VALUE);
                boolean usable = label != null && value != null && label.isTextual() && value.isTextual();
                if (usable && lines.size() < DETAILS_MAX_LINES) {
                    lines.add(new String[] {cut(label.asText()), cut(value.asText())});
                }
            }
        } catch (IOException e) {
            return new ArrayList<>();
        }
        return lines;
    }

    private static String cut(String value) {
        return value.length() <= DETAIL_TEXT_MAX ? value : value.substring(0, DETAIL_TEXT_MAX - 1) + "…";
    }

    // The table of the lines, or an empty string when there are none; every label and value is escaped.
    private static String detailsTable(List<String[]> lines) {
        if (lines.isEmpty()) {
            return "";
        }
        StringBuilder table = new StringBuilder("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\""
                + " style=\"margin:0 0 8px 0; border-top:1px solid #e4ebe8;\">\n");
        for (String[] line : lines) {
            table.append("  <tr>\n    <td valign=\"top\" style=\"width:40%; padding:10px 12px 10px 0; font-size:14px; line-height:22px;"
                            + " color:#718582; border-bottom:1px solid #e4ebe8;\">").append(MailHtml.escape(line[0])).append("</td>\n")
                    .append("    <td valign=\"top\" align=\"right\" style=\"padding:10px 0; font-size:14px; line-height:22px; font-weight:600;"
                            + " color:#233b3b; border-bottom:1px solid #e4ebe8; word-break:break-word;\">")
                    .append(MailHtml.escape(line[1]).replace("\n", "<br>")).append("</td>\n  </tr>\n");
        }
        return table.append("</table>").toString();
    }

    // The grey line a mail list shows beside the subject: the start of the Body on one line.
    private static String preheaderOf(String title, String body) {
        String oneLine = body.replaceAll("\\s+", " ").strip();
        if (oneLine.isEmpty()) {
            oneLine = title;
        }
        return oneLine.length() <= PREHEADER_MAX ? oneLine : oneLine.substring(0, PREHEADER_MAX - 1) + "…";
    }

    // Plain-text alternative with the same Title, Body, detail lines and link as the HTML (SPECS B7).
    private static String plainText(String title, String body, List<String[]> details, MailLayout.Action action) {
        StringBuilder text = new StringBuilder("UniPass — Vé liên thông giao thông công cộng Hà Nội\n\n")
                .append(title).append("\n\n")
                .append(body).append("\n\n");
        for (String[] line : details) {
            text.append(line[0]).append(": ").append(line[1]).append("\n");
        }
        if (!details.isEmpty()) {
            text.append("\n");
        }
        if (action != null) {
            text.append(action.label()).append(": ").append(action.url()).append("\n\n");
        }
        return text.append("Đây là email tự động, vui lòng không trả lời.\n© 2026 UniPass\n").toString();
    }
}
