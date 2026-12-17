package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ride.RidePlace;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;
import vn.unipass.enums.LedgerCardKind;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.LedgerSummaryCode;
import vn.unipass.enums.RideStatus;
import vn.unipass.mapper.LedgerEntryMapper;

/** Turns ledger lines into the statement the passenger reads. Source: docs/database/05-account-wallet.md §6 rule 1. */
final class WalletStatementComposer {

    private WalletStatementComposer() {
    }

    private record RideKey(long rideId, LocalDate businessDate) {
    }

    /**
     * Attaches the route and stops already stored on the ride, and, when {@code groupFarePairs} is set, folds a hold and
     * its release on the same ride into one card. The amount kept is the stored hold minus the stored release.
     */
    static List<LedgerEntryResponse> present(List<LedgerEntryRecord> linesNewestFirst, List<RidePlace> places,
            LedgerEntryMapper mapper, boolean groupFarePairs) {
        Map<RideKey, RidePlace> placeByRide = new HashMap<>();
        for (RidePlace place : places) {
            placeByRide.put(new RideKey(place.rideId(), place.businessDate()), place);
        }

        Map<RideKey, LedgerEntryRecord> holdByRide = new HashMap<>();
        Map<RideKey, LedgerEntryRecord> releaseByRide = new HashMap<>();
        if (groupFarePairs) {
            for (LedgerEntryRecord line : linesNewestFirst) {
                RideKey key = keyOf(line);
                if (key == null) {
                    continue;
                }
                if (line.entryType() == LedgerEntryType.FARE_HOLD) {
                    holdByRide.putIfAbsent(key, line);
                } else if (line.entryType() == LedgerEntryType.FARE_RELEASE) {
                    releaseByRide.putIfAbsent(key, line);
                }
            }
        }

        Set<RideKey> folded = new HashSet<>();
        List<LedgerEntryResponse> presented = new ArrayList<>();
        for (LedgerEntryRecord line : linesNewestFirst) {
            RideKey key = keyOf(line);
            RidePlace place = key == null ? null : placeByRide.get(key);
            LedgerEntryRecord hold = key == null ? null : holdByRide.get(key);
            LedgerEntryRecord release = key == null ? null : releaseByRide.get(key);
            boolean farePairLine = line.entryType() == LedgerEntryType.FARE_HOLD || line.entryType() == LedgerEntryType.FARE_RELEASE;
            boolean usedWholeHold = hold != null && release == null && place != null && place.status() == RideStatus.COMPLETED;
            if (groupFarePairs && farePairLine && hold != null && (release != null || usedWholeHold)) {
                if (!folded.add(key)) {
                    continue;
                }
                presented.add(release == null ? tripWithoutRelease(hold, place, mapper) : trip(hold, release, place, mapper));
                continue;
            }
            presented.add(lineOf(line, place, mapper));
        }
        return presented;
    }

    private static LedgerEntryResponse trip(LedgerEntryRecord hold, LedgerEntryRecord release, RidePlace place,
            LedgerEntryMapper mapper) {
        LedgerEntryRecord newer = isNewer(release, hold) ? release : hold;
        LedgerEntryResponse response = mapper.toResponse(newer);
        response.setCardKind(LedgerCardKind.TRIP);
        response.setSummaryCode(LedgerSummaryCode.TRIP);
        response.setHeldVnd(hold.amountVnd());
        response.setReleasedVnd(release.amountVnd());
        response.setPaidVnd(hold.amountVnd() >= release.amountVnd() ? hold.amountVnd() - release.amountVnd() : null);
        fillPlace(response, place);
        return response;
    }

    // The rider used the whole hold, so the ledger has no release line. The card still shows a refund of zero.
    private static LedgerEntryResponse tripWithoutRelease(LedgerEntryRecord hold, RidePlace place, LedgerEntryMapper mapper) {
        LedgerEntryResponse response = mapper.toResponse(hold);
        response.setCardKind(LedgerCardKind.TRIP);
        response.setSummaryCode(LedgerSummaryCode.TRIP);
        response.setHeldVnd(hold.amountVnd());
        response.setReleasedVnd(0L);
        response.setPaidVnd(hold.amountVnd());
        fillPlace(response, place);
        return response;
    }

    private static LedgerEntryResponse lineOf(LedgerEntryRecord line, RidePlace place, LedgerEntryMapper mapper) {
        LedgerEntryResponse response = mapper.toResponse(line);
        response.setCardKind(LedgerCardKind.LINE);
        response.setSummaryCode(summaryOf(line, place));
        fillPlace(response, place);
        return response;
    }

    private static LedgerSummaryCode summaryOf(LedgerEntryRecord line, RidePlace place) {
        return switch (line.entryType()) {
            case FARE_HOLD -> place != null && place.status() == RideStatus.EXIT_INFERRED
                    ? LedgerSummaryCode.HOLD_KEPT
                    : LedgerSummaryCode.HOLD_OPEN;
            case FARE_RELEASE -> LedgerSummaryCode.RELEASE;
            case FARE_CHARGE -> LedgerSummaryCode.CHARGE;
            case TICKET_PURCHASE -> LedgerSummaryCode.TICKET;
            default -> null;
        };
    }

    private static void fillPlace(LedgerEntryResponse response, RidePlace place) {
        if (place == null) {
            return;
        }
        response.setRouteName(place.routeName());
        response.setBoardingStopName(place.boardingStopName());
        response.setAlightingStopName(place.alightingStopName());
    }

    private static RideKey keyOf(LedgerEntryRecord line) {
        if (line.source().rideId() == null || line.source().rideBusinessDate() == null) {
            return null;
        }
        return new RideKey(line.source().rideId(), line.source().rideBusinessDate());
    }

    private static boolean isNewer(LedgerEntryRecord left, LedgerEntryRecord right) {
        int byTime = left.postedAt().compareTo(right.postedAt());
        if (byTime != 0) {
            return byTime > 0;
        }
        return left.ledgerEntryId() > right.ledgerEntryId();
    }
}
