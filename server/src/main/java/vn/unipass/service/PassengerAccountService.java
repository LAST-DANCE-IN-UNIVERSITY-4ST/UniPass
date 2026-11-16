package vn.unipass.service;

import java.util.Optional;
import java.util.UUID;
import vn.unipass.dto.response.wallet.TransitAccountResponse;

/**
 * The logged-in passenger's own transit account, created on first use if the registration flow never opened one
 * (UNI-38 Q6: no code anywhere else creates tblTransitAccount). Source: docs/database/05-account-wallet.md §4.1.
 */
public interface PassengerAccountService {

    /** The caller's open (not CLOSED) transit account; opens a new STORED_VALUE, ACTIVE one if none exists yet. */
    TransitAccountResponse findMine();

    /**
     * Id of the logged-in passenger's open transit account, empty when nobody is logged in, the user is not a passenger or
     * no open account exists. Writes nothing, unlike {@link #findMine()} (read-only callers; .vibe/UNI-91/SPECS.md Q17, Q19).
     */
    Optional<UUID> findMyOpenAccountId();
}
