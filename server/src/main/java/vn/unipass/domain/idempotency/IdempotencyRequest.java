package vn.unipass.domain.idempotency;

import java.util.UUID;
import vn.unipass.enums.IdempotencyScope;

/**
 * What the caller of {@code IdempotencyService.execute} says about one command.
 *
 * @param scope        create an order or pay
 * @param userAccountId the logged-in caller; null when a system calls (stored as SYSTEM, Q9)
 * @param clientKey    the key the client sent, at most 70 characters (Q10 a)
 * @param fingerprint  the business fields of the command joined in a fixed order; only its SHA-256 is stored (Q7 a)
 * @param responseCode the status stored with a successful answer and given back on a repeat (D6)
 */
public record IdempotencyRequest(IdempotencyScope scope, UUID userAccountId, String clientKey, String fingerprint, int responseCode) {

    /** A request whose success code is 200. */
    public IdempotencyRequest(IdempotencyScope scope, UUID userAccountId, String clientKey, String fingerprint) {
        this(scope, userAccountId, clientKey, fingerprint, 200);
    }
}
