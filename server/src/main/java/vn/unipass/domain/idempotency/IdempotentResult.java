package vn.unipass.domain.idempotency;

/**
 * The answer of one command. On a repeat of a command that already finished, {@code body} and {@code responseCode} are the
 * ones stored the first time and {@code replayed} is true (Q8).
 */
public record IdempotentResult<T>(T body, int responseCode, boolean replayed) {}
