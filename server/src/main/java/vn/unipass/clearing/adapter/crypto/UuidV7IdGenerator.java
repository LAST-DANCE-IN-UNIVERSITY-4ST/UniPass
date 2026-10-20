package vn.unipass.clearing.adapter.crypto;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.IdGenerator;
import vn.unipass.shared.domain.UuidV7;

/** IdGenerator producing UUIDv7 from the clock and a secure random source. Source: docs/database/01-iam-rbac.md §3, SPECS P15. */
@Component
public class UuidV7IdGenerator implements IdGenerator {

    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** Wires the clock. Source: P15. */
    public UuidV7IdGenerator(Clock clock) {
        this.clock = clock;
    }

    /** Returns a new UUIDv7. Source: P15. */
    @Override
    public UUID next() {
        return UuidV7.next(clock, random);
    }
}
