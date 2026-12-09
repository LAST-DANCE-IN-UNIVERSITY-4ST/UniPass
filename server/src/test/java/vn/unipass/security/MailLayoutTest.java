package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.security.MailLayout.Action;
import vn.unipass.security.MailLayout.Page;

/** UNI-98 TEST.md U1–U4: the frame every UniPass mail is wrapped in (SPECS B1–B4, Q7). */
class MailLayoutTest {

    private static final MailLayout LAYOUT = MailLayout.fromClasspath();
    private static final String MARKER = "NOI-DUNG-DUY-NHAT";

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    @Test
    @DisplayName("U1 the frame has the language, the title, the hidden preheader, the brand, the content once, the footer, and no placeholder left")
    void u1_frameHasEveryPart() {
        String html = LAYOUT.wrap(new Page("Tiêu đề thư", "Dòng xem trước", "<p>" + MARKER + "</p>", null));

        assertThat(html).contains("lang=\"vi\"", "<title>Tiêu đề thư</title>", "Dòng xem trước", "UniPass",
                "Vé liên thông giao thông công cộng Hà Nội", "Đây là email tự động, vui lòng không trả lời.", "© 2026 UniPass");
        assertThat(count(html, MARKER)).isEqualTo(1);
        assertThat(html).doesNotContain("{{").doesNotContain("<a href");
    }

    @Test
    @DisplayName("U1 every placeholder of the frame file stands once, outside a comment (the 2026-11-25 defect: a comment that named a placeholder was filled too)")
    void u1_frameFileHasEachPlaceholderOnceOutsideComments() throws IOException {
        String file = new String(MailLayout.class.getResourceAsStream("/mail/layout.html").readAllBytes(), StandardCharsets.UTF_8);
        String withoutComments = file.replaceAll("(?s)<!--.*?-->", "");

        for (String name : new String[] {"subject", "preheader", "content", "button"}) {
            assertThat(count(file, "{{" + name + "}}")).as(name + " in the file").isEqualTo(1);
            assertThat(count(withoutComments, "{{" + name + "}}")).as(name + " outside comments").isEqualTo(1);
        }
    }

    @Test
    @DisplayName("U2 an action gives one button with its label and address and a copy-the-link line; no action gives no button (SPECS B3, B4, Q3)")
    void u2_actionButton() {
        String withButton = LAYOUT.wrap(new Page("S", "P", "<p>x</p>", new Action("Duyệt kỳ ngay", "https://unipass.example/approvals/S1")));
        String without = LAYOUT.wrap(new Page("S", "P", "<p>x</p>", null));

        assertThat(count(withButton, ">Duyệt kỳ ngay</a>")).isEqualTo(1);
        assertThat(withButton).contains("href=\"https://unipass.example/approvals/S1\"", "Nếu nút không mở được, sao chép liên kết này vào trình duyệt");
        assertThat(without).doesNotContain("Nếu nút không mở được").doesNotContain("<a href");
    }

    @Test
    @DisplayName("U3 text values are escaped once; the content, already HTML built by the caller, is not escaped again")
    void u3_escaping() {
        String html = LAYOUT.wrap(new Page("<b>&\"", "a < b", "<i>đã dựng</i> &amp; xong", new Action("Nhấn <đây>", "https://x/?a=1&b=2")));

        assertThat(html).contains("&lt;b&gt;&amp;&quot;", "a &lt; b", "Nhấn &lt;đây&gt;", "https://x/?a=1&amp;b=2");
        assertThat(html).contains("<i>đã dựng</i> &amp; xong").doesNotContain("&amp;amp;");
    }

    @Test
    @DisplayName("U3 a value that contains a placeholder name is written as text, never filled a second time")
    void u3_singlePass() {
        String html = LAYOUT.wrap(new Page("{{content}}", "{{button}}", "<p>" + MARKER + "</p>", null));

        assertThat(count(html, MARKER)).isEqualTo(1);
        assertThat(html).contains("<title>{{content}}</title>");
    }

    @ParameterizedTest(name = "U4 {0}")
    @ValueSource(strings = {"javascript:alert(1)", "ftp://x/y", "//evil.example/x", "/approvals/S1"})
    @DisplayName("U4 a button that does not open an http(s) address is refused")
    void u4_unsafeAddressIsRefused(String url) {
        assertThatThrownBy(() -> LAYOUT.wrap(new Page("S", "P", "<p>x</p>", new Action("Mở", url))))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
