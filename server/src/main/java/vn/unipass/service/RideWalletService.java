package vn.unipass.service;

import vn.unipass.dto.request.wallet.ChargeFareCommand;
import vn.unipass.dto.request.wallet.HoldFareCommand;
import vn.unipass.dto.request.wallet.ReleaseFareCommand;
import vn.unipass.dto.response.wallet.FareChargeResult;
import vn.unipass.dto.response.wallet.FareHoldResult;
import vn.unipass.dto.response.wallet.FareReleaseResult;

/**
 * The Wallet interface of module Thu for module Đo: hold when boarding an electronic bus, release the surplus when alighting,
 * charge once at a metro gate. Called by the tap logic, so it checks no logged-in user and has no HTTP endpoint.
 * Every line goes through {@link LedgerService#post}. A repeated call for the same ride writes nothing more.
 * Source: srs-05 UP-WAL-05..07; docs/specs/architecture/03-giao-dien-module.md (Wallet); UNI-27 Q1, Q5, Q9.
 */
public interface RideWalletService {

    /**
     * Writes DR FARE_HOLD for the fare from the boarding stop to the end of the route, or refuses with INSUFFICIENT_BALANCE
     * when the balance is below it. WALLET_NOT_FOUND and WALLET_NOT_ACTIVE for an account that cannot pay.
     */
    FareHoldResult holdFare(HoldFareCommand command);

    /**
     * Writes CR FARE_RELEASE for hold minus the real fare, under the fare rule the hold used. Writes nothing when that is 0.
     * FARE_HOLD_NOT_FOUND without a hold, FARE_EXCEEDS_HOLD when the real fare is above it. A rider who never alights has no call.
     */
    FareReleaseResult releaseFare(ReleaseFareCommand command);

    /** Writes DR FARE_CHARGE once for the metro fare between two stations, or refuses like {@link #holdFare}. */
    FareChargeResult chargeFare(ChargeFareCommand command);
}
