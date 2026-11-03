package vn.unipass.service;

import java.time.OffsetDateTime;
import java.util.Optional;
import vn.unipass.domain.ride.TapRecord;
import vn.unipass.dto.response.wallet.FareMediumLookup;

/** Optional IMPOSSIBLE_TRAVEL alert after an ALLOW tap. Source: srs-10b; UNI-100 Q1 a. */
public interface FraudTravelAlertService {

    void checkAfterTap(FareMediumLookup medium, OffsetDateTime tappedAt, Optional<TapRecord> priorAllowTap);
}
