package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.GeminiOcrProperties;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.SystemLogService;

@ExtendWith(OutputCaptureExtension.class)
class GeminiOcrTransportTest {
    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/test:generateContent";
    private static final String KEY = "fake-ocr-access-key";
    private static final String PRIVATE_DETAIL = "private-ocr-diagnostic";

    private final GeminiOcrProperties properties = new GeminiOcrProperties(KEY, "test", "", 1000L, 1);
    private final RestTemplate rest = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(rest).build();
    private final MockMultipartFile photo = new MockMultipartFile("image", "test.png", "image/png", new byte[] {1});
    private final StringBuilder audit = new StringBuilder();
    private final SystemLogService log = (service, method, level, message) -> audit.append(message);

    @Test
    void cccdUsesHeaderAndKeepsProviderResponsePrivate(CapturedOutput output) {
        var service = new GeminiCccdOcrServiceImpl(properties, rest, new ObjectMapper(), log);
        server.expect(requestTo(ENDPOINT)).andExpect(header("x-goog-api-key", KEY))
                .andRespond(withBadRequest().body(PRIVATE_DETAIL));

        var error = assertThrows(AppException.class, () -> service.extract(photo, photo));

        server.verify();
        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_OCR_FAILED);
        assertThat(audit.toString()).isEqualTo("Gemini OCR HTTP 400");
        assertThat(output.getAll()).doesNotContain(KEY, PRIVATE_DETAIL);
        assertThat(error.getMessage()).doesNotContain(KEY, PRIVATE_DETAIL);
    }

    @Test
    void entitlementUsesHeaderAndKeepsConnectionDetailsPrivate(CapturedOutput output) {
        var service = new GeminiEntitlementOcrServiceImpl(properties, rest, new ObjectMapper(), log);
        server.expect(requestTo(ENDPOINT)).andExpect(header("x-goog-api-key", KEY))
                .andRespond(withException(new IOException(PRIVATE_DETAIL)));

        var error = assertThrows(AppException.class, () -> service.extract("PRIORITY_STUDENT", photo, null));

        server.verify();
        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_OCR_UNAVAILABLE);
        assertThat(audit.toString()).isEqualTo("Gemini OCR unreachable");
        assertThat(output.getAll()).doesNotContain(KEY, PRIVATE_DETAIL);
        assertThat(error.getMessage()).doesNotContain(KEY, PRIVATE_DETAIL);
    }
}
