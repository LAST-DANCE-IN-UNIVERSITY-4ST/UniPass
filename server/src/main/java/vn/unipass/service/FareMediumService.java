package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.response.wallet.FareMediumLookup;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.dto.response.wallet.QrCodeResponse;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.MediumType;

/**
 * The FareMedium interface of module Thu for module Đo and for the passenger API: one active card per account, the 30-second QR,
 * and finding the account behind a QR. It checks no logged-in user and has no HTTP endpoint of its own; the passenger API wraps it
 * in {@link PassengerFareMediumService}. Source: srs-05 UP-WAL-02..04; docs/specs/architecture/03-giao-dien-module.md; UNI-28 Q2.
 */
public interface FareMediumService {

    /**
     * Attaches a new card of the given type to the account as ACTIVE. APP_QR, NFC_CARD: refused with ACTIVE_CARD_ALREADY_EXISTS while
     * the account has one ACTIVE already. NFC_CARD, CCCD_CHIP need the card UID; the same UID is refused with FARE_MEDIUM_ALREADY_BOUND
     * in any status. CCCD_CHIP never counts toward the limit (UP-WAL-04). The account must exist and be ACTIVE.
     */
    FareMediumResponse activateCard(UUID transitAccountId, MediumType mediumType, String cardUid);

    /** Blocks (BLOCKED) or reports lost (LOST) an ACTIVE card. The reason is required. A blocked card is never activated again. */
    FareMediumResponse blockMedium(UUID fareMediumId, FareMediumStatus status, String reason);

    /**
     * Changes the card type in one transaction: blocks the ACTIVE card (if any) with the reason, then activates the new one. When the
     * new card cannot be activated the old one stays ACTIVE (UP-WAL-03).
     */
    FareMediumResponse switchCard(UUID transitAccountId, MediumType newType, String cardUid, String reason);

    /** Issues the QR of an ACTIVE APP_QR card, valid for 30 seconds from now. Earlier QRs stay valid until their own 30 seconds end. */
    QrCodeResponse issueQr(UUID fareMediumId);

    /**
     * Finds the card and account behind a QR. QR_CODE_INVALID for a malformed or wrongly signed text, QR_CODE_EXPIRED at 30 seconds of
     * age or more, FARE_MEDIUM_NOT_FOUND / FARE_MEDIUM_NOT_ACTIVE for a card that is missing or cannot be used.
     */
    FareMediumLookup findByQr(String qrCode);

    /** Public key (X.509, Base64) that gate devices use to verify the QR offline. */
    String qrPublicKey();
}
