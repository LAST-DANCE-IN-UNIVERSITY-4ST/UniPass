package vn.unipass.clearing.adapter.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.random.RandomGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit behavior U20 of .vibe/UNI-13/TEST.md (UP-IAM-13: six digits). */
class SecureRandomOtpCodeGeneratorTest {

    @Test
    @DisplayName("U20 a small random number keeps its leading zeros: 123 → 000123")
    void u20_leadingZerosAreKept() {
        RandomGenerator returns123 = new RandomGenerator() {
            @Override
            public long nextLong() {
                return 123;
            }

            @Override
            public int nextInt(int bound) {
                return 123;
            }
        };

        String code = new SecureRandomOtpCodeGenerator(returns123).next();

        assertThat(code).isEqualTo("000123"); // UP-IAM-13
    }
}
