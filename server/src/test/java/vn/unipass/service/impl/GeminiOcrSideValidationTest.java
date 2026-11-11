package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

class GeminiOcrSideValidationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("CCCD accepts FRONT then BACK only")
    void cccdAcceptsFrontThenBack() {
        assertThatCode(() -> GeminiCccdOcrServiceImpl.assertExpectedCccdSides("FRONT", "BACK"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("CCCD rejects two FRONT images")
    void cccdRejectsTwoFronts() {
        assertThatThrownBy(() -> GeminiCccdOcrServiceImpl.assertExpectedCccdSides("FRONT", "FRONT"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.IDENTITY_OCR_WRONG_SIDE);
    }

    @Test
    @DisplayName("CCCD rejects swapped sides")
    void cccdRejectsSwappedSides() {
        assertThatThrownBy(() -> GeminiCccdOcrServiceImpl.assertExpectedCccdSides("BACK", "FRONT"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.IDENTITY_OCR_WRONG_SIDE);
    }

    @Test
    @DisplayName("CCCD rejects non-CCCD image")
    void cccdRejectsNotCccd() {
        assertThatThrownBy(() -> GeminiCccdOcrServiceImpl.assertExpectedCccdSides("NOT_CCCD", "BACK"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.IDENTITY_OCR_NOT_CCCD);
    }

    @Test
    @DisplayName("Entitlement OCR accepts documentMatch true")
    void entitlementAcceptsMatch() {
        ObjectNode fields = mapper.createObjectNode().put("documentMatch", true);
        assertThatCode(() -> GeminiEntitlementOcrServiceImpl.assertDocumentMatches(fields))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Entitlement OCR rejects wrong document")
    void entitlementRejectsWrongDocument() {
        ObjectNode fields = mapper.createObjectNode().put("documentMatch", false);
        assertThatThrownBy(() -> GeminiEntitlementOcrServiceImpl.assertDocumentMatches(fields))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.ENTITLEMENT_OCR_WRONG_DOCUMENT);
    }
}
