package vn.unipass.domain.guard;

/** One refused tap of a simulated card (QR_CODE_EXPIRED, INSUFFICIENT_BALANCE or TAP_ALREADY_IN) at a moment on a device slot. */
public record SimAttempt(long offsetSeconds, int deviceSlot, String resultCode) {
}
