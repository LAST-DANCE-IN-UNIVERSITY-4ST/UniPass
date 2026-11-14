package vn.unipass.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.RideProperties;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.ride.RideRecord;
import vn.unipass.domain.ride.TapRecord;
import vn.unipass.dto.request.tap.TapRequest;
import vn.unipass.dto.request.wallet.ChargeFareCommand;
import vn.unipass.dto.request.wallet.HoldFareCommand;
import vn.unipass.dto.request.wallet.ReleaseFareCommand;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.dto.response.tap.TapResponse;
import vn.unipass.dto.response.ticket.TicketActivationResult;
import vn.unipass.dto.response.wallet.FareChargeResult;
import vn.unipass.dto.response.wallet.FareHoldResult;
import vn.unipass.dto.response.wallet.FareMediumLookup;
import vn.unipass.dto.response.wallet.FareReleaseResult;
import vn.unipass.dto.response.wallet.InsufficientBalanceData;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.entity.TicketProduct;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.CoverageType;
import vn.unipass.enums.DistanceSource;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.RideFareStatus;
import vn.unipass.enums.RideStatus;
import vn.unipass.enums.TapResultCode;
import vn.unipass.enums.TapType;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.enums.TransportMode;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AccountBalanceJdbcRepository;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerTicketRepository;
import vn.unipass.repository.RideJdbcRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.TapEventJdbcRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.repository.TicketProductRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.FareService;
import vn.unipass.service.FraudTravelAlertService;
import vn.unipass.service.NetworkQuery;
import vn.unipass.service.RideWalletService;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.RideSignalListener;
import vn.unipass.repository.PassengerRepository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.NotificationRenderer;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TapService;
import vn.unipass.service.TicketLifecycle;
import vn.unipass.service.calculator.DtiAllocationCalculator;
import vn.unipass.service.calculator.Ring1WaiverCalculator;

/** Tap-in/out orchestration calling module Thu wallet and ticket interfaces. Source: docs/database/07-afc-events-rides.md §4.4. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TapServiceImpl implements TapService {

    FareMediumService fareMediumService;
    TicketLifecycle ticketLifecycle;
    RideWalletService rideWalletService;
    FareService fareService;
    NetworkQuery networkQuery;
    FraudTravelAlertService fraudTravelAlertService;
    TapEventJdbcRepository tapEventJdbcRepository;
    RideJdbcRepository rideJdbcRepository;
    RouteRepository routeRepository;
    RouteVariantRepository routeVariantRepository;
    RouteVariantStopRepository routeVariantStopRepository;
    AfcDeviceRepository afcDeviceRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    PassengerTicketRepository passengerTicketRepository;
    TicketProductRepository ticketProductRepository;
    TransitAccountRepository transitAccountRepository;
    StopRepository stopRepository;
    AccountBalanceJdbcRepository accountBalanceJdbcRepository;
    RideProperties rideProperties;
    SystemLogService systemLogService;
    Clock clock;
    NotificationPublisher notificationPublisher;
    PassengerRepository passengerRepository;
    RideSignalListener rideSignalListener;
    TapDenialNotifier tapDenialNotifier;
    TapAttemptRecorder tapAttemptRecorder;

    @Override
    @Transactional
    public TapResponse processTap(TapRequest request) {
        try {
            return processTapChecked(request);
        } catch (AppException refusal) {
            // The refused tap rolls back; its record is written on its own so staff can count and explain refusals (UNI-89 R5 b).
            recordRefusal(request, refusal);
            throw refusal;
        }
    }

    // The medium is read again, outside the recorder's own transaction, so a QR that cannot be read never spoils the record.
    private void recordRefusal(TapRequest request, AppException refusal) {
        UUID mediumId = null;
        UUID accountId = null;
        try {
            FareMediumLookup medium = fareMediumService.findByQr(request.getQrCode().strip());
            mediumId = medium.fareMediumId();
            accountId = medium.transitAccountId();
        } catch (RuntimeException ignored) {
            log.debug("[TapService.recordRefusal] QR not readable, the refusal is kept without a medium");
        }
        tapAttemptRecorder.record(request, refusal, mediumId, accountId);
    }

    // Processes one tap at a gate; the refusals it throws are recorded by processTap.
    private TapResponse processTapChecked(TapRequest request) {
        log.info("[TapService.processTap] device {} seq {} direction {}", request.getDeviceId(), request.getDeviceSeq(),
                request.getDirection());
        OffsetDateTime tappedAt = request.getTappedAt() != null ? request.getTappedAt() : OffsetDateTime.now(clock);
        LocalDate businessDate = LedgerBusinessDate.of(tappedAt.toInstant());
        OffsetDateTime receivedAt = OffsetDateTime.now(clock);

        Optional<TapRecord> replay = tapEventJdbcRepository.findByDeviceAndSeq(
                request.getDeviceId(), request.getDeviceSeq(), businessDate);
        if (replay.isPresent()) {
            TapResponse replayed = toResponse(replay.get(), findRideForTap(replay.get()));
            systemLogService.log("TapService", "processTap", "INFO",
                    "replay " + request.getDirection() + " device=" + request.getDeviceId()
                            + " result=" + replayed.resultCode());
            return replayed;
        }

        AfcDevice device = afcDeviceRepository.findById(request.getDeviceId())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_KEY));
        if (!"ACTIVE".equalsIgnoreCase(device.getStatus())) {
            throw new AppException(ErrorCode.DEVICE_NOT_OPERATIONAL);
        }
        Route route = routeRepository.findById(request.getRouteId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        if (!isRouteOperational(route, businessDate)) {
            throw new AppException(ErrorCode.ROUTE_NOT_OPERATIONAL);
        }
        Stop stopEntity = stopRepository.findById(request.getStopId())
                .orElseThrow(() -> new AppException(ErrorCode.STOP_NOT_FOUND));
        if (!"ACTIVE".equalsIgnoreCase(stopEntity.getStatus())) {
            throw new AppException(ErrorCode.STOP_NOT_OPERATIONAL);
        }

        List<RouteVariant> activeVariants = activeVariantsOf(route.getRouteId(), businessDate);
        if (activeVariants.isEmpty()) {
            throw new AppException(ErrorCode.ROUTE_NOT_OPERATIONAL);
        }

        FareMediumLookup medium = fareMediumService.findByQr(request.getQrCode().strip());
        Optional<TapRecord> priorAllow = tapEventJdbcRepository.findLastAllowByMedium(medium.fareMediumId());

        TapType tapType = "ALIGHT".equalsIgnoreCase(request.getDirection()) ? TapType.OUT : TapType.IN;
        TapResponse response = tapType == TapType.IN
                ? tapIn(request, businessDate, tappedAt, receivedAt, route, activeVariants, medium)
                : tapOut(request, businessDate, tappedAt, receivedAt, route, activeVariants, medium);

        systemLogService.log("TapService", "processTap", response.allowed() ? "INFO" : "WARN",
                request.getDirection() + " route=" + request.getRouteId() + " stop=" + request.getStopId()
                        + " result=" + response.resultCode()
                        + (response.rideId() == null ? "" : " ride=" + response.rideId()));
        if (response.allowed()) {
            fraudTravelAlertService.checkAfterTap(medium, tappedAt, priorAllow);
            signalRideChangedAfterCommit(medium.transitAccountId());
        }
        return response;
    }

    private TapResponse tapIn(TapRequest request, LocalDate businessDate, OffsetDateTime tappedAt, OffsetDateTime receivedAt,
            Route route, List<RouteVariant> activeVariants, FareMediumLookup medium) {
        // Resolve a valid travel direction before creating any tap or ride. Terminal stations depart on the opposite variant.
        BoardingResolution boarding = resolveBoardingVariant(activeVariants, request.getStopId(), request.getRouteDirection());
        RouteVariant variant = boarding.variant();
        RouteVariantStop stop = boarding.stop();

        // Serialize concurrent tap-in on the same medium; UX_tblRide_OneOpenPerMedium is the DB backstop.
        if (!rideJdbcRepository.lockFareMedium(medium.fareMediumId())) {
            throw new AppException(ErrorCode.FARE_MEDIUM_NOT_FOUND);
        }
        // Forgotten tap-out: a new BOARD on another mode closes the open ride through the end of its route.
        // A second metro BOARD stays TAP_ALREADY_IN — the station gate still requires a tap-out.
        Integer closedMissedRouteId = null;
        String closedMissedRouteName = null;
        Long closedMissedFareVnd = null;
        String closedMissedMode = null;
        Optional<RideRecord> previousOpen = rideJdbcRepository.findOpenByFareMedium(medium.fareMediumId());
        if (previousOpen.isPresent()) {
            RideRecord open = previousOpen.get();
            boolean openMetro = open.modeId() == 2;
            if (openMetro && route.getModeId() == 2) {
                throw new AppException(ErrorCode.TAP_ALREADY_IN);
            }
            closedMissedFareVnd = openMetro ? closeMissedMetro(open, tappedAt) : closeMissedAlight(open, tappedAt);
            closedMissedRouteId = open.routeId();
            closedMissedRouteName = routeRepository.findById(open.routeId()).map(Route::getRouteName).orElse(null);
            closedMissedMode = openMetro ? "METRO" : "BUS";
        }
        int seqNo = stop.getSeqNo();
        TransportMode mode = route.getModeId() == 2 ? TransportMode.METRO : TransportMode.BUS;
        int organizationId = networkQuery.operatorOrganizationId(route.getRouteId(), businessDate);
        String zone = networkQuery.zoneCode(request.getStopId());
        UUID passengerId = passengerIdOf(medium.transitAccountId());

        CoverageDecision decision = decideCoverage(route, zone, businessDate, passengerId, medium, tappedAt, mode, variant, seqNo);

        long tapId = writeTap(request, TapType.IN, businessDate, tappedAt, receivedAt, medium, decision.ticketId(),
                TapResultCode.ALLOW, null, variant.getRouteVariantId());

        RideRecord draft = new RideRecord(
                0L,
                businessDate,
                tapId,
                businessDate,
                null,
                null,
                medium.fareMediumId(),
                medium.transitAccountId(),
                passengerId,
                decision.ticketId(),
                decision.coverage(),
                route.getRouteId(),
                variant.getRouteVariantId(),
                organizationId,
                route.getModeId(),
                stop.getStopId(),
                null,
                tappedAt,
                null,
                decision.distanceM(),
                decision.distanceSource(),
                false,
                decision.fareRuleId(),
                decision.baseFareVnd(),
                decision.perKmVnd(),
                decision.paymentClass(),
                decision.heldAmountVnd(),
                null,
                decision.fareAmountVnd(),
                decision.fareWeightMilli(),
                RideStatus.OPEN,
                decision.fareStatus());

        long rideId;
        try {
            rideId = rideJdbcRepository.insertOpen(draft);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent BOARD after another thread re-opened; surface the same business error.
            throw new AppException(ErrorCode.TAP_ALREADY_IN);
        }
        Long fareAmount = decision.fareAmountVnd();
        Long balance = null;

        if (decision.coverage() == CoverageType.STORED_VALUE) {
            if (mode == TransportMode.METRO) {
                // Metro PAYG wallet: verify minimum entry balance (flag fall 8,000 VND) and open gate with no FARE_HOLD.
                // Actual station-pair fare is charged once via FARE_CHARGE on tap-out.
                verifyMetroWalletEntry(medium.transitAccountId(), passengerId, route, stop, tappedAt, businessDate,
                        decision.baseFareVnd(), rideId, decision.fareRuleId(), decision.fareWeightMilli());
                balance = currentBalanceOrNull(medium.transitAccountId());
                fareAmount = null;
            } else {
                try {
                    FareHoldResult hold = rideWalletService.holdFare(new HoldFareCommand(
                            medium.transitAccountId(), rideId, businessDate, variant.getRouteVariantId(), seqNo, businessDate, mode));
                    balance = hold.balanceVnd();
                    fareAmount = hold.heldAmountVnd();
                    rideJdbcRepository.updateAfterTapIn(rideId, businessDate, hold.heldAmountVnd(), hold.fareRuleId(),
                            RideFareStatus.PENDING, null, decision.fareWeightMilli());
                } catch (AppException ex) {
                    if (ex.getErrorCode() == ErrorCode.INSUFFICIENT_BALANCE) {
                        // The tap-in rolls back, so the notice is saved in its own transaction (UNI-87).
                        tapDenialNotifier.insufficientBalance(passengerId, route.getRouteName(), stopName(stop.getStopId()),
                                NotificationFormats.dateTime(tappedAt), currentBalanceOrNull(medium.transitAccountId()));
                    }
                    throw ex;
                }
            }
        } else {
            balance = currentBalanceOrNull(medium.transitAccountId());
        }

        return TapResponse.builder().allowed(true).resultCode(TapResultCode.ALLOW).tapEventId(tapId).rideId(rideId)
                .rideStatus(RideStatus.OPEN).fareAmountVnd(fareAmount).balanceVnd(balance).releasedAmountVnd(null)
                .closedMissedRouteId(closedMissedRouteId)
                .closedMissedRouteName(closedMissedRouteName)
                .closedMissedFareVnd(closedMissedFareVnd)
                .closedMissedMode(closedMissedMode)
                .tappedAt(tappedAt)
                .coverageType(decision.coverage().name())
                .ticketProductCode(ticketProductCodeOf(decision.ticketId()))
                .originStopName(stopNameOrNull(stop.getStopId()))
                .routeVariantName(variant.getVariantName())
                .build();
    }

    private TapResponse tapOut(TapRequest request, LocalDate businessDate, OffsetDateTime tappedAt, OffsetDateTime receivedAt,
            Route route, List<RouteVariant> activeVariants, FareMediumLookup medium) {
        Optional<RideRecord> openOpt = rideJdbcRepository.findOpenByFareMedium(medium.fareMediumId());
        if (openOpt.isEmpty()) {
            // Idempotent ALIGHT: same QR after a successful tap-out returns the closed ride, no second DB write.
            return rideJdbcRepository.findLatestClosedByFareMedium(medium.fareMediumId())
                    .map(this::toIdempotentAlightResponse)
                    .orElseThrow(() -> new AppException(ErrorCode.TAP_OUT_WITHOUT_IN));
        }
        RideRecord open = openOpt.get();
        if (Duration.between(open.boardedAt(), tappedAt).toHours() > rideProperties.maxOpenHours()) {
            throw new AppException(ErrorCode.TAP_OUT_WITHOUT_IN);
        }
        if (open.routeId() != route.getRouteId()) {
            throw new AppException(ErrorCode.WRONG_EXIT_ROUTE);
        }
        if (request.getStopId().equals(open.originStopId())) {
            throw new AppException(ErrorCode.SAME_ORIGIN_DESTINATION);
        }

        AlightingResolution resolved = resolveAlightingVariant(open, activeVariants, request.getStopId());
        RouteVariant variant = resolved.variant();
        RouteVariantStop origin = resolved.origin();
        RouteVariantStop alight = resolved.alight();

        TransportMode mode = route.getModeId() == 2 ? TransportMode.METRO : TransportMode.BUS;
        int distance = networkQuery.distanceMetres(variant.getRouteVariantId(), origin.getSeqNo(), alight.getSeqNo());
        FareWeightRateResponse rate = fareService.getFareWeightRate(mode, businessDate);
        long weightMilli = DtiAllocationCalculator.weightMilli(1, distance, rate.getBaseFareVnd(), rate.getPerKmVnd());

        long tapId = writeTap(request, TapType.OUT, businessDate, tappedAt, receivedAt, medium, open.passengerTicketId(),
                TapResultCode.ALLOW, null, variant.getRouteVariantId());

        Long released = null;
        long fareAmount = 0L;
        Long balance = null;
        RideFareStatus fareStatus = open.fareStatus();

        if (open.coverageType() == CoverageType.STORED_VALUE) {
            if (mode == TransportMode.METRO && open.heldAmountVnd() == null) {
                FareChargeResult charge = chargeMetroAtExit(medium.transitAccountId(), open, variant.getRouteVariantId(),
                        origin.getSeqNo(), alight.getSeqNo(), route, alight, tappedAt);
                fareAmount = charge.chargedAmountVnd();
                balance = charge.balanceVnd();
                released = null;
                fareStatus = RideFareStatus.CHARGED;
            } else {
                long heldVnd = open.heldAmountVnd() != null ? open.heldAmountVnd() : 0L;
                FareReleaseResult release = releaseBusHoldAtExit(open, variant.getRouteVariantId(),
                        origin.getSeqNo(), alight.getSeqNo());
                released = release.releasedAmountVnd();
                fareAmount = heldVnd - released;
                balance = release.balanceVnd();
                fareStatus = RideFareStatus.CHARGED;
            }
        } else if (open.coverageType() == CoverageType.TIME_PASS) {
            fareStatus = RideFareStatus.COVERED_BY_PASS;
            balance = currentBalanceOrNull(medium.transitAccountId());
        } else {
            fareAmount = open.fareAmountVnd() != null ? open.fareAmountVnd() : 0L;
            balance = currentBalanceOrNull(medium.transitAccountId());
        }

        rideJdbcRepository.completeRide(open.rideId(), open.businessDate(), variant.getRouteVariantId(), tapId, businessDate,
                alight.getStopId(), tappedAt, distance, DistanceSource.TAP_PAIR.name(), released, fareAmount, weightMilli,
                RideStatus.COMPLETED, fareStatus);

        if (open.coverageType() == CoverageType.STORED_VALUE) {
            notifyRideCharged(medium.transitAccountId(), fareAmount, released, balance, route, origin.getStopId(), alight.getStopId(),
                    open.boardedAt(), tappedAt, distance, open.rideId());
        }

        return TapResponse.builder().allowed(true).resultCode(TapResultCode.ALLOW).tapEventId(tapId).rideId(open.rideId())
                .rideStatus(RideStatus.COMPLETED).fareAmountVnd(fareAmount).balanceVnd(balance)
                .releasedAmountVnd(released).tappedAt(tappedAt)
                .coverageType(open.coverageType().name())
                .ticketProductCode(ticketProductCodeOf(open.passengerTicketId()))
                .originStopName(stopNameOrNull(origin.getStopId()))
                .destinationStopName(stopNameOrNull(alight.getStopId()))
                .distanceM(distance)
                .routeVariantName(variant.getVariantName())
                .build();
    }

    // Tells the wallet owner what the ride cost: the fare already written on the ride (hold minus release), never recomputed.
    // A ride that charged nothing is not announced. Source: UNI-81 Q18; CLAUDE.md "Electronic bus" hold and release.
    private void notifyRideCharged(UUID transitAccountId, long fareAmountVnd, Long releasedVnd, Long balanceVnd, Route route,
            Integer boardStopId, Integer alightStopId, OffsetDateTime boardedAt, OffsetDateTime alightedAt, int distanceMetres,
            long rideId) {
        if (transitAccountId == null || fareAmountVnd <= 0) {
            return;
        }
        transitAccountRepository.findById(transitAccountId).map(TransitAccount::getPassengerId).ifPresent(passengerId ->
                notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.RIDE_CHARGED, passengerId,
                        Map.of("routeName", route.getRouteName(), "boardStop", stopName(boardStopId), "boardedAt", NotificationFormats.dateTime(boardedAt),
                                "alightStop", stopName(alightStopId), "alightedAt", NotificationFormats.dateTime(alightedAt),
                                "distanceKm", NotificationFormats.kilometres(distanceMetres),
                                "refundLine", releasedVnd != null && releasedVnd > 0
                                        ? " Đã hoàn lại " + NotificationRenderer.formatMoney(releasedVnd) + " phần tạm giữ dư." : "",
                                "balanceLine", balanceVnd != null ? " Số dư còn lại: " + NotificationRenderer.formatMoney(balanceVnd) + "." : ""),
                        Map.of("amount", fareAmountVnd), Map.of("rideId", rideId))));
    }

    // The stop name for a notification text; the id when the stop row is gone.
    private String stopName(Integer stopId) {
        return stopRepository.findById(stopId).map(Stop::getStopName).orElse("điểm dừng " + stopId);
    }

    /**
     * Missed metro tap-out when the passenger boards a bus: charge the wallet once for the entry station through
     * the terminal (FARE_CHARGE), then close the ride. A period pass or free ride is closed without a debit.
     *
     * @return fare charged, or 0 when the ride was not a pay-as-you-go wallet
     */
    private long closeMissedMetro(RideRecord open, OffsetDateTime closedAt) {
        if (open.coverageType() != CoverageType.STORED_VALUE || open.heldAmountVnd() != null) {
            return closeMissedAlight(open, closedAt);
        }
        if (open.routeVariantId() == null || open.originStopId() == null || open.transitAccountId() == null) {
            throw new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND);
        }
        RouteVariantStop terminal = routeVariantStopRepository
                .findByRouteVariantIdAndIsTerminalTrue(open.routeVariantId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        RouteVariantStop origin = routeVariantStopRepository
                .findByRouteVariantIdAndStopId(open.routeVariantId(), open.originStopId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        Route metroRoute = routeRepository.findById(open.routeId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        FareChargeResult charge = chargeMetroAtExit(open.transitAccountId(), open, open.routeVariantId(),
                origin.getSeqNo(), terminal.getSeqNo(), metroRoute, terminal, closedAt);
        int distance = networkQuery.distanceMetres(open.routeVariantId(), origin.getSeqNo(), terminal.getSeqNo());
        FareWeightRateResponse rate = fareService.getFareWeightRate(TransportMode.METRO, open.businessDate());
        long weightMilli = DtiAllocationCalculator.weightMilli(1, distance, rate.getBaseFareVnd(), rate.getPerKmVnd());
        rideJdbcRepository.closeAsExitInferred(open.rideId(), open.businessDate(), terminal.getStopId(), closedAt,
                distance, charge.chargedAmountVnd(), weightMilli, RideFareStatus.CHARGED);
        log.info("[TapService.closeMissedMetro] Closed ride {} as EXIT_INFERRED, charged {} VND to terminal {}",
                open.rideId(), charge.chargedAmountVnd(), terminal.getStopId());
        return charge.chargedAmountVnd();
    }

    /**
     * Missed alight on a new BOARD: keep the full hold (release 0), destination = terminal of the open ride's variant.
     * Source: docs/database/07-afc-events-rides.md §6 point 5–8 (EXIT_INFERRED).
     *
     * @return fare kept on the closed ride (the bus hold, or 0 when the ride was not a wallet charge)
     */
    private long closeMissedAlight(RideRecord open, OffsetDateTime closedAt) {
        if (open.routeVariantId() == null || open.originStopId() == null) {
            throw new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND);
        }
        RouteVariantStop terminal = routeVariantStopRepository
                .findByRouteVariantIdAndIsTerminalTrue(open.routeVariantId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        RouteVariantStop origin = routeVariantStopRepository
                .findByRouteVariantIdAndStopId(open.routeVariantId(), open.originStopId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        int distance = networkQuery.distanceToTerminalMetres(open.routeVariantId(), origin.getSeqNo());
        TransportMode mode = open.modeId() == 2 ? TransportMode.METRO : TransportMode.BUS;
        FareWeightRateResponse rate = fareService.getFareWeightRate(mode, open.businessDate());
        long weightMilli = DtiAllocationCalculator.weightMilli(1, distance, rate.getBaseFareVnd(), rate.getPerKmVnd());

        long fareAmount = 0L;
        RideFareStatus fareStatus = open.fareStatus();
        if (open.coverageType() == CoverageType.STORED_VALUE) {
            // No FARE_RELEASE — hold stands as the charged fare through end of route.
            fareAmount = open.heldAmountVnd() != null ? open.heldAmountVnd() : 0L;
            fareStatus = RideFareStatus.CHARGED;
        } else if (open.coverageType() == CoverageType.TIME_PASS) {
            fareStatus = RideFareStatus.COVERED_BY_PASS;
        } else if (open.coverageType() == CoverageType.FREE_ENTITLEMENT) {
            fareStatus = open.fareStatus() == RideFareStatus.WAIVED ? RideFareStatus.WAIVED : RideFareStatus.COVERED_BY_FREE;
            fareAmount = 0L;
        } else if (open.fareAmountVnd() != null) {
            fareAmount = open.fareAmountVnd();
        }

        rideJdbcRepository.closeAsExitInferred(
                open.rideId(), open.businessDate(), terminal.getStopId(), closedAt, distance, fareAmount, weightMilli, fareStatus);
        log.info("[TapService.closeMissedAlight] Closed ride {} as EXIT_INFERRED at terminal stop {}", open.rideId(),
                terminal.getStopId());
        systemLogService.log("TapService", "closeMissedAlight", "INFO",
                "ride=" + open.rideId() + " EXIT_INFERRED terminalStop=" + terminal.getStopId() + " fare=" + fareAmount);
        return fareAmount;
    }

    private TapResponse toIdempotentAlightResponse(RideRecord ride) {
        return TapResponse.builder()
                .allowed(true)
                .resultCode(TapResultCode.ALLOW)
                .denyReason(null)
                .tapEventId(ride.tapOutId())
                .rideId(ride.rideId())
                .rideStatus(ride.status())
                .fareAmountVnd(ride.fareAmountVnd())
                .balanceVnd(currentBalanceOrNull(ride.transitAccountId()))
                .releasedAmountVnd(ride.releasedAmountVnd())
                .tappedAt(ride.alightedAt())
                .coverageType(ride.coverageType().name())
                .ticketProductCode(ticketProductCodeOf(ride.passengerTicketId()))
                .originStopName(stopNameOrNull(ride.originStopId()))
                .destinationStopName(stopNameOrNull(ride.destinationStopId()))
                .distanceM(ride.distanceM())
                .build();
    }

    private Long currentBalanceOrNull(UUID transitAccountId) {
        if (transitAccountId == null) {
            return null;
        }
        var balance = accountBalanceJdbcRepository.findBalance(transitAccountId);
        return balance.isPresent() ? balance.getAsLong() : null;
    }

    private CoverageDecision decideCoverage(Route route, String zone, LocalDate businessDate, UUID passengerId,
            FareMediumLookup medium, OffsetDateTime tappedAt, TransportMode mode, RouteVariant variant, int seqNo) {
        if (Ring1WaiverCalculator.qualifiesForRing1Waiver(
                Boolean.TRUE.equals(route.getIsSubsidized()),
                zone,
                businessDate,
                isTouristRoute(route))) {
            int distanceM = networkQuery.distanceToTerminalMetres(variant.getRouteVariantId(), seqNo);
            return CoverageDecision.waived(distanceM, weightFor(mode, businessDate, distanceM));
        }
        if (hasFreeEntitlement(passengerId, businessDate)) {
            int distanceM = networkQuery.distanceToTerminalMetres(variant.getRouteVariantId(), seqNo);
            return CoverageDecision.free(distanceM, weightFor(mode, businessDate, distanceM));
        }
        if (ticketLifecycle.isUsable(medium.transitAccountId(), tappedAt)) {
            TicketActivationResult activation = ticketLifecycle.activateOnFirstTap(medium.transitAccountId(), tappedAt);
            int distanceM = networkQuery.distanceToTerminalMetres(variant.getRouteVariantId(), seqNo);
            return CoverageDecision.timePass(activation.passengerTicketId(), distanceM, weightFor(mode, businessDate, distanceM));
        }
        if (mode == TransportMode.METRO) {
            FareQuoteResponse entryQuote = fareService.calculateFare(FareQuoteRequest.builder()
                    .transportMode(TransportMode.METRO)
                    .paymentClass(PaymentClass.ELECTRONIC)
                    .distanceMetres(0)
                    .onDate(businessDate)
                    .build());
            FareWeightRateResponse rate = fareService.getFareWeightRate(mode, businessDate);
            return CoverageDecision.metroWallet(entryQuote.getFareRuleId(), rate.getBaseFareVnd(), rate.getPerKmVnd());
        }
        FareWeightRateResponse rate = fareService.getFareWeightRate(mode, businessDate);
        int holdDistance = networkQuery.distanceToTerminalMetres(variant.getRouteVariantId(), seqNo);
        long weight = DtiAllocationCalculator.weightMilli(1, holdDistance, rate.getBaseFareVnd(), rate.getPerKmVnd());
        return CoverageDecision.wallet(holdDistance, rate.getBaseFareVnd(), rate.getPerKmVnd(), weight);
    }

    private record CoverageDecision(
            CoverageType coverage,
            RideFareStatus fareStatus,
            UUID ticketId,
            Integer distanceM,
            String distanceSource,
            Integer fareRuleId,
            Integer baseFareVnd,
            Integer perKmVnd,
            PaymentClass paymentClass,
            Long heldAmountVnd,
            Long fareAmountVnd,
            Long fareWeightMilli) {

        static CoverageDecision waived(int distanceM, long weight) {
            return new CoverageDecision(CoverageType.FREE_ENTITLEMENT, RideFareStatus.WAIVED, null, distanceM,
                    DistanceSource.TERMINAL_DEFAULT.name(), null, null, null, null, null, 0L, weight);
        }

        static CoverageDecision free(int distanceM, long weight) {
            return new CoverageDecision(CoverageType.FREE_ENTITLEMENT, RideFareStatus.COVERED_BY_FREE, null, distanceM,
                    DistanceSource.TERMINAL_DEFAULT.name(), null, null, null, null, null, 0L, weight);
        }

        static CoverageDecision timePass(UUID ticketId, int distanceM, long weight) {
            return new CoverageDecision(CoverageType.TIME_PASS, RideFareStatus.COVERED_BY_PASS, ticketId, distanceM,
                    DistanceSource.TERMINAL_DEFAULT.name(), null, null, null, null, null, 0L, weight);
        }

        static CoverageDecision wallet(int distanceM, int base, int perKm, long weight) {
            return new CoverageDecision(CoverageType.STORED_VALUE, RideFareStatus.PENDING, null, distanceM, null, null, base,
                    perKm, PaymentClass.ELECTRONIC, null, null, weight);
        }

        static CoverageDecision metroWallet(Integer fareRuleId, int base, int perKm) {
            return new CoverageDecision(CoverageType.STORED_VALUE, RideFareStatus.PENDING, null, null, null, fareRuleId, base,
                    perKm, PaymentClass.ELECTRONIC, null, null, null);
        }
    }

    // Checks active wallet + minimum metro entry balance (flag fall 8,000 VND) without posting a FARE_HOLD line.
    private void verifyMetroWalletEntry(UUID transitAccountId, UUID passengerId, Route route, RouteVariantStop stop,
            OffsetDateTime tappedAt, LocalDate businessDate, Integer minEntryVnd, long rideId, Integer fareRuleId,
            Long fareWeightMilli) {
        TransitAccount account = transitAccountRepository.findById(transitAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }
        long balance = currentBalanceOrNull(transitAccountId) != null ? currentBalanceOrNull(transitAccountId) : 0L;
        long required = minEntryVnd != null ? minEntryVnd.longValue() : 0L;
        if (balance < required) {
            tapDenialNotifier.insufficientBalance(passengerId, route.getRouteName(), stopName(stop.getStopId()),
                    NotificationFormats.dateTime(tappedAt), balance);
            throw new AppException(
                    ErrorCode.INSUFFICIENT_BALANCE,
                    ErrorCode.INSUFFICIENT_BALANCE.getMessage(),
                    InsufficientBalanceData.builder()
                            .balanceVnd(balance)
                            .requiredAmountVnd(required)
                            .shortfallVnd(required - balance)
                            .build());
        }
        rideJdbcRepository.updateAfterTapIn(rideId, businessDate, null, fareRuleId, RideFareStatus.PENDING, null, fareWeightMilli);
    }

    private FareChargeResult chargeMetroAtExit(UUID transitAccountId, RideRecord open, int routeVariantId, int fromSeqNo,
            int toSeqNo, Route route, RouteVariantStop alight, OffsetDateTime tappedAt) {
        try {
            return rideWalletService.chargeFare(new ChargeFareCommand(
                    transitAccountId, open.rideId(), open.businessDate(), routeVariantId, fromSeqNo, toSeqNo, open.businessDate()));
        } catch (AppException ex) {
            if (ex.getErrorCode() == ErrorCode.INSUFFICIENT_BALANCE) {
                tapDenialNotifier.insufficientBalance(open.passengerId(), route.getRouteName(), stopName(alight.getStopId()),
                        NotificationFormats.dateTime(tappedAt), currentBalanceOrNull(transitAccountId));
            }
            throw ex;
        }
    }

    private long writeTap(TapRequest request, TapType tapType, LocalDate businessDate, OffsetDateTime tappedAt,
            OffsetDateTime receivedAt, FareMediumLookup medium, UUID ticketId, TapResultCode result, String denyReason,
            Integer routeVariantId) {
        return tapEventJdbcRepository.insert(businessDate, request.getDeviceId(), request.getDeviceSeq(), tappedAt, receivedAt,
                false, tapType, medium.fareMediumId(), medium.transitAccountId(), ticketId, request.getStopId(), routeVariantId,
                result, denyReason);
    }

    // After the tap commits, tells the passenger's open QR screen to reload its ride (display signal only, never fails the tap).
    private void signalRideChangedAfterCommit(UUID transitAccountId) {
        Runnable signal = () -> {
            try {
                UUID passengerId = passengerIdOf(transitAccountId);
                if (passengerId == null) {
                    return;
                }
                passengerRepository.findById(passengerId).map(Passenger::getUserAccountId).ifPresent(rideSignalListener::onRideChanged);
            } catch (RuntimeException e) {
                log.warn("[TapService.signalRideChanged] skipped: {}", e.getMessage());
            }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            signal.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                signal.run();
            }
        });
    }

    private UUID passengerIdOf(UUID transitAccountId) {
        return transitAccountRepository.findById(transitAccountId).map(TransitAccount::getPassengerId).orElse(null);
    }

    /**
     * Tourist exclusion for RING1 waiver (UP-RIDE-07). RouteKind BUS_TOURIST (UNI-100 Q9 Answer a; V24 CK).
     * Source: docs/database/00-danh-gia-va-pham-vi.md §1; docs/database/02 §4.4 / §7.
     */
    private static boolean isTouristRoute(Route route) {
        return "BUS_TOURIST".equals(route.getRouteKind());
    }

    private boolean hasFreeEntitlement(UUID passengerId, LocalDate onDate) {
        if (passengerId == null) {
            return false;
        }
        return !passengerEntitlementRepository.findActiveByPassengerAndClass(passengerId, "FREE", onDate).isEmpty();
    }

    private long weightFor(TransportMode mode, LocalDate onDate, int distanceM) {
        FareWeightRateResponse rate = fareService.getFareWeightRate(mode, onDate);
        return DtiAllocationCalculator.weightMilli(1, distanceM, rate.getBaseFareVnd(), rate.getPerKmVnd());
    }

    private Optional<RideRecord> findRideForTap(TapRecord tap) {
        if (tap.tapType() == TapType.IN) {
            return rideJdbcRepository.findOpenByFareMedium(tap.fareMediumId());
        }
        return Optional.empty();
    }

    private TapResponse toResponse(TapRecord tap, Optional<RideRecord> ride) {
        Long balance = currentBalanceOrNull(tap.transitAccountId());
        Long fare = ride.map(r -> r.status() == RideStatus.OPEN && r.heldAmountVnd() != null ? r.heldAmountVnd() : r.fareAmountVnd())
                .orElse(null);
        return TapResponse.builder()
                .allowed(tap.resultCode() == TapResultCode.ALLOW)
                .resultCode(tap.resultCode())
                .denyReason(tap.denyReason())
                .tapEventId(tap.tapEventId())
                .rideId(ride.map(RideRecord::rideId).orElse(null))
                .rideStatus(ride.map(RideRecord::status).orElse(null))
                .fareAmountVnd(fare)
                .balanceVnd(balance)
                .releasedAmountVnd(ride.map(RideRecord::releasedAmountVnd).orElse(null))
                .tappedAt(tap.tappedAt())
                .coverageType(ride.map(r -> r.coverageType().name()).orElse(null))
                .ticketProductCode(ticketProductCodeOf(ride.map(RideRecord::passengerTicketId).orElse(tap.presentedTicketId())))
                .originStopName(ride.map(r -> stopNameOrNull(r.originStopId())).orElse(null))
                .destinationStopName(ride.map(r -> stopNameOrNull(r.destinationStopId())).orElse(null))
                .distanceM(ride.map(RideRecord::distanceM).orElse(null))
                .build();
    }

    private String stopNameOrNull(Integer stopId) {
        if (stopId == null) {
            return null;
        }
        return stopRepository.findById(stopId).map(Stop::getStopName).orElse(null);
    }

    private String ticketProductCodeOf(UUID passengerTicketId) {
        if (passengerTicketId == null) {
            return null;
        }
        return passengerTicketRepository.findById(passengerTicketId)
                .map(PassengerTicket::getTicketProductId)
                .flatMap(ticketProductRepository::findById)
                .map(TicketProduct::getProductCode)
                .orElse(null);
    }

    private static boolean isRouteOperational(Route route, LocalDate onDate) {
        if (!"ACTIVE".equalsIgnoreCase(route.getStatus())) {
            return false;
        }
        return route.getClosedDate() == null || !onDate.isAfter(route.getClosedDate());
    }

    private List<RouteVariant> activeVariantsOf(int routeId, LocalDate onDate) {
        return routeVariantRepository.findByRouteId(routeId).stream()
                .filter(v -> v.getValidTo() == null || !onDate.isAfter(v.getValidTo()))
                .toList();
    }

    private record BoardingResolution(RouteVariant variant, RouteVariantStop stop) {
    }

    private record AlightingResolution(RouteVariant variant, RouteVariantStop origin, RouteVariantStop alight) {
    }

    private BoardingResolution resolveBoardingVariant(List<RouteVariant> activeVariants, int stopId, String preferredDirection) {
        List<BoardingResolution> onRoute = new ArrayList<>();
        List<BoardingResolution> valid = new ArrayList<>();
        for (RouteVariant variant : activeVariants) {
            Optional<RouteVariantStop> stopOpt = routeVariantStopRepository
                    .findByRouteVariantIdAndStopId(variant.getRouteVariantId(), stopId);
            if (stopOpt.isEmpty()) {
                continue;
            }
            BoardingResolution candidate = new BoardingResolution(variant, stopOpt.get());
            onRoute.add(candidate);
            if (hasOnwardDestination(variant.getRouteVariantId(), stopOpt.get())) {
                valid.add(candidate);
            }
        }
        if (onRoute.isEmpty()) {
            throw new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND);
        }
        if (valid.isEmpty()) {
            throw new AppException(ErrorCode.NO_VALID_DESTINATION);
        }
        if (preferredDirection != null && !preferredDirection.isBlank()) {
            String dir = preferredDirection.strip();
            for (BoardingResolution candidate : valid) {
                if (dir.equalsIgnoreCase(candidate.variant().getDirectionCode())) {
                    return candidate;
                }
            }
        }
        return valid.get(0);
    }

    private boolean hasOnwardDestination(int routeVariantId, RouteVariantStop boardingStop) {
        return routeVariantStopRepository.findByRouteVariantIdAndIsTerminalTrue(routeVariantId)
                .filter(terminal -> terminal.getSeqNo() > boardingStop.getSeqNo()
                        && terminal.getCumulativeDistanceM() > boardingStop.getCumulativeDistanceM())
                .isPresent();
    }

    private AlightingResolution resolveAlightingVariant(RideRecord open, List<RouteVariant> activeVariants, int alightStopId) {
        boolean stopOnRoute = activeVariants.stream().anyMatch(v -> routeVariantStopRepository
                .findByRouteVariantIdAndStopId(v.getRouteVariantId(), alightStopId).isPresent());
        if (!stopOnRoute) {
            throw new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND);
        }

        List<RouteVariant> ordered = new ArrayList<>();
        if (open.routeVariantId() != null) {
            activeVariants.stream()
                    .filter(v -> open.routeVariantId().equals(v.getRouteVariantId()))
                    .findFirst()
                    .ifPresent(ordered::add);
        }
        for (RouteVariant variant : activeVariants) {
            if (!ordered.contains(variant)) {
                ordered.add(variant);
            }
        }

        for (RouteVariant variant : ordered) {
            Optional<RouteVariantStop> originOpt = routeVariantStopRepository
                    .findByRouteVariantIdAndStopId(variant.getRouteVariantId(), open.originStopId());
            Optional<RouteVariantStop> alightOpt = routeVariantStopRepository
                    .findByRouteVariantIdAndStopId(variant.getRouteVariantId(), alightStopId);
            if (originOpt.isPresent() && alightOpt.isPresent()) {
                RouteVariantStop origin = originOpt.get();
                RouteVariantStop alight = alightOpt.get();
                if (origin.getSeqNo() < alight.getSeqNo()
                        && alight.getCumulativeDistanceM() >= origin.getCumulativeDistanceM()) {
                    return new AlightingResolution(variant, origin, alight);
                }
            }
        }
        throw new AppException(ErrorCode.NO_VALID_DESTINATION);
    }

    private FareReleaseResult releaseBusHoldAtExit(RideRecord open, int routeVariantId, int originSeqNo, int alightSeqNo) {
        try {
            return rideWalletService.releaseFare(new ReleaseFareCommand(
                    open.rideId(), open.businessDate(), routeVariantId, originSeqNo, alightSeqNo, open.fareRuleId()));
        } catch (AppException ex) {
            if (ex.getErrorCode() == ErrorCode.FARE_EXCEEDS_HOLD) {
                throw new AppException(
                        ErrorCode.FARE_EXCEEDS_HOLD,
                        "Khoản tạm giữ lúc lên không đủ cho chiều ngược lại — với xe buýt giữa tuyến đi chiều về, hãy chọn Chiều về trước khi quẹt lên");
            }
            throw ex;
        }
    }
}
