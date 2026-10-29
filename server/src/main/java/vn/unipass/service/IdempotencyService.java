package vn.unipass.service;

import java.util.function.Supplier;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;

/**
 * Runs a command that must not happen twice (create an order, pay it) behind an idempotency key. The same key with the same
 * command returns the first answer and does not run the command again. A Java interface for the sales services, no HTTP.
 * Source: srs-11 UP-PLT-01; srs-06 UP-SALE-05; docs/database/11-system-audit.md §4.3.
 */
public interface IdempotencyService {

    /**
     * Runs {@code action} once per key. First call: the action runs in the same transaction as the key, its answer is stored.
     * Same key and same command again: the stored answer comes back with {@code replayed = true} and the action does not run.
     * Same key, different command, or the first call still running: IDEMPOTENCY_CONFLICT. A blank or over-long client key:
     * IDEMPOTENCY_KEY_INVALID. If the action throws, the whole transaction rolls back, the key is gone, and the same key may be
     * sent again (UNI-29 Q4 b). The answer must be serializable to JSON and not null.
     */
    <T> IdempotentResult<T> execute(IdempotencyRequest request, Class<T> responseType, Supplier<T> action);
}
