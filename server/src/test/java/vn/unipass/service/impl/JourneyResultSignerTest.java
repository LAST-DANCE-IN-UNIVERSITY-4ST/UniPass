package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.config.JourneyProperties;
import vn.unipass.domain.journey.JourneyQuerySnapshot;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-91 TEST.md U59 (SPECS 1.52, Q70): the signature catches a changed fare, a different key and a malformed token. Plain JUnit. */
class JourneyResultSignerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static JourneyResultSigner signerWithKey(String key) {
        JourneyProperties properties = mock(JourneyProperties.class);
        when(properties.resultSigningKey()).thenReturn(key);
        return new JourneyResultSigner(MAPPER, properties);
    }

    private static JourneyQuerySnapshot snapshot() {
        return new JourneyQuerySnapshot("q-1", OffsetDateTime.of(2026, 12, 4, 8, 0, 0, 0, ZoneOffset.UTC), "BALANCED", false, false,
                List.of("FREE_ELDERLY"), "LOGIT", "v001", "MODEL",
                List.of(new JourneyQuerySnapshot.Shown(1, 1, 20, 5, 3, 0, 7000L, 0.6, "R1"),
                        new JourneyQuerySnapshot.Shown(2, 2, 25, 4, 2, 1, 5000L, 0.4, "R2")));
    }

    @Test
    @DisplayName("U59 an untouched token gives back the same search")
    void untouchedTokenIsValid() {
        JourneyResultSigner signer = signerWithKey("key-A");
        assertThat(signer.verify(signer.sign(snapshot()))).isEqualTo(snapshot());
    }

    @Test
    @DisplayName("U59 a changed fare with the old signature is refused")
    void changedFareIsRefused() {
        JourneyResultSigner signer = signerWithKey("key-A");
        String token = signer.sign(snapshot());
        int dot = token.indexOf('.');
        String payload = new String(Base64.getUrlDecoder().decode(token.substring(0, dot)), StandardCharsets.UTF_8);
        assertThat(payload).contains("\"fareVnd\":7000");
        String forged = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.replace("\"fareVnd\":7000", "\"fareVnd\":1")
                .getBytes(StandardCharsets.UTF_8)) + token.substring(dot);
        assertThatThrownBy(() -> signer.verify(forged)).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
    }

    @Test
    @DisplayName("U59 a token signed with another key is refused")
    void otherKeyIsRefused() {
        String token = signerWithKey("key-A").sign(snapshot());
        assertThatThrownBy(() -> signerWithKey("key-B").verify(token)).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
    }

    @ParameterizedTest(name = "U59 token [{0}] is refused")
    @NullSource
    @ValueSource(strings = {"", "nodot", ".sig", "payload.", "@@@.@@@"})
    void malformedTokensAreRefused(String bad) {
        JourneyResultSigner signer = signerWithKey("key-A");
        assertThatThrownBy(() -> signer.verify(bad)).isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode()).isEqualTo(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
    }

    @Test
    @DisplayName("U59 an empty signing key fails at startup")
    void emptyKeyFailsStartup() {
        assertThatThrownBy(() -> signerWithKey(" ")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> signerWithKey(null)).isInstanceOf(IllegalStateException.class);
    }
}
