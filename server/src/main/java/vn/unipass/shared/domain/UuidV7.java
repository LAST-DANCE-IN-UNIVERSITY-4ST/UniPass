package vn.unipass.shared.domain;

import java.time.Clock;
import java.util.UUID;
import java.util.random.RandomGenerator;

public final class UuidV7 {

    private static final long VERSION_7 = 0x7L << 12;
    private static final long VARIANT_RFC = 0x8000_0000_0000_0000L;
    private static final long RAND_A_MASK = 0x0FFFL;
    private static final long RAND_B_MASK = 0x3FFF_FFFF_FFFF_FFFFL;

    private UuidV7() {
    }

    /** Creates a time-ordered id: 48-bit Unix milliseconds, version 7, variant 10, random tail. Source: RFC 9562 §5.7, docs/database/01-iam-rbac.md §3. */
    public static UUID next(Clock clock, RandomGenerator random) {
        long mostSignificant = (clock.millis() << 16) | VERSION_7 | (random.nextLong() & RAND_A_MASK);
        long leastSignificant = VARIANT_RFC | (random.nextLong() & RAND_B_MASK);
        return new UUID(mostSignificant, leastSignificant);
    }
}
