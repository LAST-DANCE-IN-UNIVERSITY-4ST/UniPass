package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import vn.unipass.dto.request.wallet.BlockFareMediumRequest;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.dto.response.wallet.QrCodeResponse;

/**
 * What a passenger does with their own cards on the "Thẻ của tôi" screen. Every call checks that the logged-in user owns the transit
 * account behind the card, then uses {@link FareMediumService}. Source: docs/specs/tuan-anh/00-module-thu.md mục 6; UNI-28 Q2, Q3.
 */
public interface PassengerFareMediumService {

    /** The caller's cards, newest first; an empty list when the caller has no transit account yet. */
    List<FareMediumResponse> listMine();

    /** Activates the virtual card (APP_QR) of an account the caller owns. */
    FareMediumResponse activateAppQr(UUID transitAccountId);

    /** Blocks or reports lost a card of the caller. */
    FareMediumResponse block(UUID fareMediumId, BlockFareMediumRequest request);

    /** The current QR of a virtual card of the caller. */
    QrCodeResponse currentQr(UUID fareMediumId);
}
