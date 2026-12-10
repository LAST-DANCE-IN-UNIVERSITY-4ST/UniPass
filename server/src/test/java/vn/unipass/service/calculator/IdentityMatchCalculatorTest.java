package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Oracle for concession proof vs CCCD comparison (UNI-90 Q28). */
class IdentityMatchCalculatorTest {

    @Test
    @DisplayName("matching name and birth leaves mismatch list empty")
    void matchingProof() {
        assertThat(IdentityMatchCalculator.proofAgainstCccdMismatches(
                        "Nguyễn Văn A",
                        LocalDate.of(1990, 1, 1),
                        "Xã Y, Huyện Z, Tỉnh Hà Nội",
                        "NGUYEN VAN A",
                        "01/01/1990",
                        "Phường B, Quận C, TP Hà Nội"))
                .isEmpty();
    }

    @Test
    @DisplayName("different name is a mismatch")
    void nameMismatch() {
        assertThat(IdentityMatchCalculator.proofAgainstCccdMismatches(
                        "Nguyễn Văn A",
                        LocalDate.of(1990, 1, 1),
                        null,
                        "Trần Thị B",
                        null,
                        null))
                .containsExactly("FULL_NAME");
    }

    @Test
    @DisplayName("blank proof name is NAME_UNREADABLE")
    void nameUnreadable() {
        assertThat(IdentityMatchCalculator.proofAgainstCccdMismatches("A", null, null, "  ", null, null))
                .containsExactly("NAME_UNREADABLE");
    }

    @Test
    @DisplayName("birth on proof that differs from CCCD is a mismatch")
    void birthMismatch() {
        assertThat(IdentityMatchCalculator.proofAgainstCccdMismatches(
                        "Nguyễn Văn A",
                        LocalDate.of(1990, 1, 1),
                        null,
                        "Nguyễn Văn A",
                        "15/06/1992",
                        null))
                .containsExactly("DATE_OF_BIRTH");
    }
}