package vn.unipass.clearing.adapter.crypto;

import java.util.random.RandomGenerator;
import vn.unipass.clearing.application.port.OtpCodeGenerator;

/** Six random digits from a secure random source; leading zeros are kept. Source: srs-01 UP-IAM-13. Bean: clearing.config.IamConfig. */
public class SecureRandomOtpCodeGenerator implements OtpCodeGenerator {

    private static final int CODE_SPACE = 1_000_000;

    private final RandomGenerator random;

    /** Wires the random source (SecureRandom in production). Source: UP-IAM-13. */
    public SecureRandomOtpCodeGenerator(RandomGenerator random) {
        this.random = random;
    }

    /** Returns a code from 000000 to 999999. Source: UP-IAM-13. */
    @Override
    public String next() {
        return String.format("%06d", random.nextInt(CODE_SPACE));
    }
}
