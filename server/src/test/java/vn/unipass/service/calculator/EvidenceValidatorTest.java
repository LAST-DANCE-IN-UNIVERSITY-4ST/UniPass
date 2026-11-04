package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.request.clearing.DisputeStatementRequest;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Unit tests for EvidenceValidator and statement request validation (TEST.md U1–U17). Pure, boots no server.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-19, 20, 29; docs/database/08-revenue-clearing.md §4.10, §4.14.
 */
class EvidenceValidatorTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    @DisplayName("U1 validateContentType accepts application/pdf")
    void u1_acceptsPdf() {
        assertThatCode(() -> EvidenceValidator.validateContentType("application/pdf", "evidence.pdf"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U2 validateContentType accepts image/png")
    void u2_acceptsPng() {
        assertThatCode(() -> EvidenceValidator.validateContentType("image/png", "evidence.png"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U3 validateContentType accepts image/jpeg")
    void u3_acceptsJpeg() {
        assertThatCode(() -> EvidenceValidator.validateContentType("image/jpeg", "evidence.jpg"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U5 validateContentType accepts docx (QT §13.1 mục 4)")
    void u5_acceptsDocx() {
        assertThatCode(() -> EvidenceValidator.validateContentType(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "evidence.docx"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U5 validateContentType accepts xlsx (QT §13.1 mục 4)")
    void u5_acceptsXlsx() {
        assertThatCode(() -> EvidenceValidator.validateContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "evidence.xlsx"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U5 validateContentType accepts csv as text/csv (QT §13.1 mục 4)")
    void u5_acceptsCsvTextCsv() {
        assertThatCode(() -> EvidenceValidator.validateContentType("text/csv", "evidence.csv"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U5 validateContentType accepts csv as application/vnd.ms-excel (browsers send it for csv)")
    void u5_acceptsCsvMsExcel() {
        assertThatCode(() -> EvidenceValidator.validateContentType("application/vnd.ms-excel", "evidence.csv"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U6 validateContentType rejects a macro workbook (.xlsm)")
    void u6_rejectsXlsm() {
        assertThatThrownBy(() -> EvidenceValidator.validateContentType(
                "application/vnd.ms-excel.sheet.macroEnabled.12", "evidence.xlsm"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
    }

    @Test
    @DisplayName("U6 validateContentType rejects a content type that does not match the extension")
    void u6_rejectsMismatchedType() {
        assertThatThrownBy(() -> EvidenceValidator.validateContentType("application/pdf", "evidence.xlsx"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
    }

    @Test
    @DisplayName("U5 validateContentType rejects text/plain")
    void u5_rejectsTextPlain() {
        assertThatThrownBy(() -> EvidenceValidator.validateContentType("text/plain", "evidence.txt"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED);
    }

    @Test
    @DisplayName("U6 validateSize accepts 5 MB exactly (5,242,880 bytes)")
    void u6_acceptsExact5Mb() {
        assertThatCode(() -> EvidenceValidator.validateSize(5_242_880L, 5_242_880L))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U7 validateSize rejects 5 MB + 1 byte")
    void u7_rejectsOver5MbByOneByte() {
        assertThatThrownBy(() -> EvidenceValidator.validateSize(5_242_881L, 5_242_880L))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_SIZE_EXCEEDED);
    }

    @Test
    @DisplayName("U8 validateSize rejects 6 MB file (UP-CLR-29)")
    void u8_rejects6Mb() {
        assertThatThrownBy(() -> EvidenceValidator.validateSize(6_291_456L, 5_242_880L))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_SIZE_EXCEEDED);
    }

    @Test
    @DisplayName("U9 validateSize rejects 0-byte empty file")
    void u9_rejectsEmptyFile() {
        assertThatThrownBy(() -> EvidenceValidator.validateSize(0L, 5_242_880L))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_EMPTY);
    }

    @Test
    @DisplayName("U10 validateCount accepts 4 existing files (allows 5th)")
    void u10_accepts4Files() {
        assertThatCode(() -> EvidenceValidator.validateCount(4L, 5))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U11 validateCount rejects 6th file when 5 already exist (UP-CLR-29)")
    void u11_rejects6thFile() {
        assertThatThrownBy(() -> EvidenceValidator.validateCount(5L, 5))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.EVIDENCE_FILE_COUNT_EXCEEDED);
    }

    @Test
    @DisplayName("U12 sha256 computes correct 64-char hex digest")
    void u12_computesSha256() {
        byte[] bytes = "UniPass".getBytes(StandardCharsets.UTF_8);
        String hash = EvidenceValidator.sha256(bytes);
        assertThat(hash).hasSize(64).matches("^[a-f0-9]{64}$");
        // Known SHA-256 for "UniPass": c2ab33d4aefdf9e6e26c0562cadc0893d9bd08b4813e472081c555f6cf6ff472
        assertThat(hash).isEqualTo("c2ab33d4aefdf9e6e26c0562cadc0893d9bd08b4813e472081c555f6cf6ff472");
    }

    @Test
    @DisplayName("U13 DisputeStatementRequest rejects blank comment")
    void u13_rejectsBlankDisputeComment() {
        DisputeStatementRequest request = new DisputeStatementRequest("   ");
        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    @DisplayName("U14 DisputeStatementRequest rejects comment longer than 500 characters")
    void u14_rejectsTooLongDisputeComment() {
        DisputeStatementRequest request = new DisputeStatementRequest("A".repeat(501));
        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    @DisplayName("U15 metresToKm converts 50,000 m to 50.0 km (UP-CLR-19, demo 500k bus)")
    void u15_converts50000mTo50km() {
        assertThat(EvidenceValidator.metresToKm(50_000L)).isEqualTo(50.0);
    }

    @Test
    @DisplayName("U16 metresToKm converts 40,000 m to 40.0 km (UP-CLR-19, demo 500k metro)")
    void u16_converts40000mTo40km() {
        assertThat(EvidenceValidator.metresToKm(40_000L)).isEqualTo(40.0);
    }

    @Test
    @DisplayName("U17 statementNo formats CLR-20261001-001-TRANSERCO-V2 for version 2 (UP-CLR-23)")
    void u17_formatsStatementNoV2() {
        String statementNo = SettlementNumbers.statementNo("CLR-20261001-001", "TRANSERCO", 2);
        assertThat(statementNo).isEqualTo("CLR-20261001-001-TRANSERCO-V2");
    }
}

