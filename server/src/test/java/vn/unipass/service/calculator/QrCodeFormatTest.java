package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-28 TEST.md U1 and U2: the text form of the QR, pure and without Spring. */
class QrCodeFormatTest {

    private static final UUID ID = UUID.fromString("3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b");

    @Test
    @DisplayName("UNI-28 U1 a QR is UP1.<id>.<seconds>.<signature>, splits back into its three parts, and the signed payload is UP1|<id>|<seconds> (Q6, Q7)")
    void u1_buildAndParse() {
        byte[] signature = {1, 2, 3, (byte) 250};

        String qr = QrCodeFormat.build(ID, 1793000000L, signature);
        QrCodeFormat.Parts parts = QrCodeFormat.parse(qr);

        assertThat(qr).startsWith("UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000.");
        assertThat(parts.fareMediumId()).isEqualTo(ID);
        assertThat(parts.issuedAtEpochSeconds()).isEqualTo(1793000000L);
        assertThat(parts.signature()).isEqualTo(signature);
        assertThat(new String(QrCodeFormat.payload(ID, 1793000000L), StandardCharsets.UTF_8))
                .isEqualTo("UP1|3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b|1793000000");
    }

    @ParameterizedTest(name = "U2 malformed [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {
            "abc",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000.AQID.extra",
            "UP1.not-a-uuid.1793000000.AQID",
            "UP1.3F2B8C1E-5D0A-4B7E-8A39-1C2D3E4F5A6B.1793000000.AQID",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.soon.AQID",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.-5.AQID",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.0793000000.AQID",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000.",
            "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000.!!!",
            "UP2.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000.AQID"})
    @DisplayName("UNI-28 U2 anything that is not exactly the QR form is QR_CODE_INVALID, never another exception (1.5, Q7, Q9)")
    void u2_malformed(String text) {
        AppException error = assertThrows(AppException.class, () -> QrCodeFormat.parse(text));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.QR_CODE_INVALID);
    }
}
