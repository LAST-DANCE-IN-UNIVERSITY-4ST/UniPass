package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.request.wallet.SetWalletPinRequest;
import vn.unipass.dto.response.wallet.WalletPinStatusResponse;

/**
 * The PIN a passenger enters for every wallet top-up (MoMo-style). One PIN per transit account, hashed the same way
 * as a login password. Source: .vibe/UNI-75/SPECS.md Q8, Q9.
 */
public interface WalletPinService {

    /**
     * Sets the PIN for the first time, or changes it. A PIN already set needs the correct currentPin
     * (CURRENT_PIN_INCORRECT otherwise); the first time, currentPin is ignored. Only the owner may call this
     * (UNAUTHORIZED otherwise, WALLET_NOT_FOUND if the account does not exist).
     */
    WalletPinStatusResponse setPin(UUID transitAccountId, SetWalletPinRequest request);

    /** The owner's own PIN status: whether one is set, and the lockout time if one is in effect. */
    WalletPinStatusResponse getStatus(UUID transitAccountId);

    /**
     * Verifies the PIN for a top-up. No PIN set yet is WALLET_PIN_NOT_SET. A lockout still in effect is
     * WALLET_PIN_LOCKED regardless of whether the PIN given is correct. A wrong PIN is WALLET_PIN_INCORRECT and
     * counts as one failed attempt; the 5th consecutive failure locks the PIN for 15 minutes. A correct PIN resets
     * the failed-attempt counter. Ownership of the account is the caller's responsibility (UNI-75 Q8).
     */
    void verifyPin(UUID transitAccountId, String pin);
}
