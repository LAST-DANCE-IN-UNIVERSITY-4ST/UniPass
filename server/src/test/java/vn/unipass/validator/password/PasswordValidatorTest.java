package vn.unipass.validator.password;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import vn.unipass.validator.password.PasswordValidator.Reason;

/** UNI-13 TEST.md U1–U7: password rules of srs-01 UP-IAM-28, Q53, Q75. */
class PasswordValidatorTest {

    @Test
    @DisplayName("U1 'Abcdef1!' (8 characters, four kinds) has no violation")
    void u1_eightCharactersFourKindsAccepted() {
        Optional<Reason> violation = PasswordValidator.findViolation("Abcdef1!");

        assertThat(violation).isEmpty(); // srs-01 §4 UP-IAM-28
    }

    @Test
    @DisplayName("U2 'Abcde1!' (7 characters) is TOO_SHORT")
    void u2_sevenCharactersTooShort() {
        Optional<Reason> violation = PasswordValidator.findViolation("Abcde1!");

        assertThat(violation).contains(Reason.TOO_SHORT); // srs-01 §4 UP-IAM-28
    }

    static Stream<Arguments> missingKinds() {
        return Stream.of(
                Arguments.of("no-uppercase", "abcdef1!", Reason.MISSING_UPPERCASE),
                Arguments.of("no-lowercase", "ABCDEF1!", Reason.MISSING_LOWERCASE),
                Arguments.of("no-digit", "Abcdefg!", Reason.MISSING_DIGIT),
                Arguments.of("no-special", "Abcdefg1", Reason.MISSING_SPECIAL));
    }

    @ParameterizedTest(name = "U3 {0}: {1}")
    @MethodSource("missingKinds")
    @DisplayName("U3 each missing kind is reported (UP-IAM-28)")
    void u3_eachMissingKindReported(String partition, String password, Reason expected) {
        Optional<Reason> violation = PasswordValidator.findViolation(password);

        assertThat(violation).contains(expected); // srs-01 §4 UP-IAM-28
    }

    @Test
    @DisplayName("U4 64 characters accepted, 65 characters TOO_LONG_CHARS")
    void u4_upperLengthBoundary() {
        String sixtyFour = "Aa1!" + "b".repeat(60);
        String sixtyFive = "Aa1!" + "b".repeat(61);

        Optional<Reason> atLimit = PasswordValidator.findViolation(sixtyFour);
        Optional<Reason> overLimit = PasswordValidator.findViolation(sixtyFive);

        assertThat(atLimit).isEmpty(); // UP-IAM-28: at most 64
        assertThat(overLimit).contains(Reason.TOO_LONG_CHARS);
    }

    @Test
    @DisplayName("U5 a Vietnamese letter is not a special character: 'Abcdefế1' is MISSING_SPECIAL")
    void u5_vietnameseLetterIsNotSpecial() {
        Optional<Reason> violation = PasswordValidator.findViolation("Abcdefế1");

        assertThat(violation).contains(Reason.MISSING_SPECIAL); // Q53
    }

    @Test
    @DisplayName("U6 any non-letter non-digit is special: 'Abcdef1_' has no violation")
    void u6_underscoreIsSpecial() {
        Optional<Reason> violation = PasswordValidator.findViolation("Abcdef1_");

        assertThat(violation).isEmpty(); // Q53
    }

    @Test
    @DisplayName("U7 29 characters but 79 UTF-8 bytes is TOO_LONG_BYTES")
    void u7_overSeventyTwoBytes() {
        String password = "Aa1!" + "ế".repeat(25);

        Optional<Reason> violation = PasswordValidator.findViolation(password);

        assertThat(violation).contains(Reason.TOO_LONG_BYTES); // Q75: at most 72 UTF-8 bytes
    }
}
