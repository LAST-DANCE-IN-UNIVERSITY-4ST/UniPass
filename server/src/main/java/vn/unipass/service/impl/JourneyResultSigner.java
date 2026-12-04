package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.config.JourneyProperties;
import vn.unipass.domain.journey.JourneyQuerySnapshot;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Signs and checks the result token of a journey search. The token carries the whole search (profile, model, every journey shown) and an
 * HMAC-SHA256 of it, so the server keeps nothing between the search and the click and a client cannot invent or change a row of the
 * dataset. A missing key fails startup. Source: .vibe/UNI-91 SPECS 1.52, Q70.
 */
@Slf4j
@Component
public class JourneyResultSigner {

    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] key;

    public JourneyResultSigner(ObjectMapper objectMapper, JourneyProperties properties) {
        this.objectMapper = objectMapper;
        if (properties.resultSigningKey() == null || properties.resultSigningKey().isBlank()) {
            throw new IllegalStateException("JOURNEY_RESULT_SIGNING_KEY is empty");
        }
        this.key = properties.resultSigningKey().getBytes(StandardCharsets.UTF_8);
    }

    /** Turns a search into "payload.signature", both base64url. Source: SPECS 1.52. */
    public String sign(JourneyQuerySnapshot snapshot) {
        try {
            byte[] payload = objectMapper.writeValueAsBytes(snapshot);
            return ENCODER.encodeToString(payload) + "." + ENCODER.encodeToString(mac(payload));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cannot serialize the journey search", e);
        }
    }

    /** Returns the search a valid token carries; a bad shape, a wrong signature or an unreadable payload is a 400. Source: SPECS 1.52. */
    public JourneyQuerySnapshot verify(String token) {
        if (token == null) {
            throw new AppException(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        }
        int dot = token.indexOf('.');
        if (dot <= 0 || dot == token.length() - 1) {
            throw new AppException(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        }
        try {
            byte[] payload = DECODER.decode(token.substring(0, dot));
            byte[] signature = DECODER.decode(token.substring(dot + 1));
            if (!MessageDigest.isEqual(mac(payload), signature)) {
                log.warn("[JourneyResultSigner.verify] signature does not match");
                throw new AppException(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
            }
            return objectMapper.readValue(payload, JourneyQuerySnapshot.class);
        } catch (IllegalArgumentException | IOException e) {
            throw new AppException(ErrorCode.JOURNEY_RESULT_TOKEN_INVALID);
        }
    }

    private byte[] mac(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return mac.doFinal(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available", e);
        }
    }
}
