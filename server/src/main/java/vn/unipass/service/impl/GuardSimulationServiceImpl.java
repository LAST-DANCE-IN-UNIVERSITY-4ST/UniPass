package vn.unipass.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.AiGuardProperties;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.SimAttempt;
import vn.unipass.domain.guard.SimCard;
import vn.unipass.domain.guard.SimRide;
import vn.unipass.domain.guard.SimTap;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.dto.response.guard.SimulationResponse;
import vn.unipass.entity.AiLabel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AiLabelRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.GuardScoringClient;
import vn.unipass.service.GuardSimulationService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.GpsStopMatcher;
import vn.unipass.service.calculator.GuardSimulationGenerator;

/**
 * Writes simulated cards into tblFareMedium (anonymous PAPER_QR_TICKET), tblTapEvent, tblTapAttempt, tblRide and tblAiLabel. Source:
 * .vibe/UNI-97/SPECS.md Q12, Q36 (a); .vibe/UNI-97/PLAN.md D8. The stops come from the seeded network; with no network it stops with an error.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class GuardSimulationServiceImpl implements GuardSimulationService {

    private static final int SIMULATED_DEVICE_BASE = 900_000;
    private static final long DEVICE_SEQ_BASE = 5_000_000_000L;
    private static final int MAX_LEGS = 120;
    private static final long CLOSE_AFTER_SECONDS = 600;
    private static final int MAX_FAR_PAIRS = 60;
    private static final int FAR_MIN_METRES = 5_000;
    private static final long MODE_SEQ_STEP = 1_000_000_000L;

    JdbcTemplate jdbcTemplate;
    AiLabelRepository aiLabelRepository;
    AiGuardProperties properties;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    Clock clock;

    // One stop on a route variant, with what a tap or a ride row needs.
    private record StopRow(int stopId, int variantId, int routeId, short modeId, double lat, double lon, int cumulativeM) {
    }

    // A ride leg on one variant (from, to) or a far pair of stops on two different variants.
    private record Leg(StopRow from, StopRow to) {
    }

    // Creates the cards of each mode once; a second call finds the SIMULATED labels of that mode and leaves it alone. Source: SPECS Q12, Q36 (a), Q57.
    @Override
    @Transactional
    public List<SimulationResponse> generate() {
        UUID actor = currentUserService.currentUserId();
        List<SimulationResponse> results = new ArrayList<>();
        for (GuardMode mode : GuardMode.values()) {
            results.add(generateMode(mode, actor));
        }
        return results;
    }

    // One mode: its own legs and far pairs, cards named by mode, labels carrying the ModeId (Q68). No refused tap without a route (Q62).
    private SimulationResponse generateMode(GuardMode mode, UUID actor) {
        if (aiLabelRepository.countByLabelSourceAndModeId("SIMULATED", mode.modeId()) > 0) {
            log.info("[GuardSimulationService.generate] simulated {} cards already exist", mode);
            return new SimulationResponse(mode.name(), properties.simNormalCards(), properties.simFraudCards(), properties.simSeed(), true);
        }
        List<Leg> legs = new ArrayList<>();
        List<Leg> farPairs = new ArrayList<>();
        loadNetwork(mode, legs, farPairs);
        if (legs.isEmpty() || farPairs.isEmpty()) {
            throw new AppException(ErrorCode.AI_GUARD_NO_NETWORK);
        }
        long seed = properties.simSeed();
        List<SimCard> cards = GuardSimulationGenerator.generate(seed, properties.simNormalCards(), properties.simFraudCards(),
                legs.size(), farPairs.size());
        OffsetDateTime start = OffsetDateTime.now(clock).minusHours(22);
        Map<Integer, Integer> organizationByRoute = new HashMap<>();

        List<Object[]> media = new ArrayList<>();
        List<Object[]> taps = new ArrayList<>();
        List<Object[]> attempts = new ArrayList<>();
        List<Object[]> rides = new ArrayList<>();
        List<AiLabel> labels = new ArrayList<>();
        long seq = DEVICE_SEQ_BASE + mode.modeId() * MODE_SEQ_STEP;
        for (SimCard card : cards) {
            UUID medium = UUID.nameUUIDFromBytes(("SIM-" + mode + "-" + seed + "-" + card.index()).getBytes(StandardCharsets.UTF_8));
            media.add(new Object[] {medium, hash("SIM-" + mode + "-" + seed + "-" + card.index()), String.format("%04d", card.index() % 10000),
                    Timestamp.from(start.toInstant()), actor, actor});
            StopRow firstStop = null;
            for (SimTap tap : card.taps()) {
                StopRow stop = resolve(tap.stopKind(), tap.stopIndex(), legs, farPairs);
                firstStop = firstStop == null ? stop : firstStop;
                OffsetDateTime at = start.plusSeconds(tap.offsetSeconds());
                taps.add(new Object[] {LedgerBusinessDate.of(at.toInstant()), SIMULATED_DEVICE_BASE + tap.deviceSlot(), seq++,
                        Timestamp.from(at.toInstant()), Timestamp.from(at.toInstant()), tap.tapType(), medium, stop.stopId(), stop.variantId()});
            }
            StopRow attemptStop = firstStop != null ? firstStop : legs.get(0).from();
            for (SimAttempt attempt : card.attempts()) {
                OffsetDateTime at = start.plusSeconds(attempt.offsetSeconds());
                attempts.add(new Object[] {LedgerBusinessDate.of(at.toInstant()), Timestamp.from(at.toInstant()),
                        SIMULATED_DEVICE_BASE + attempt.deviceSlot(), seq++, attemptStop.routeId(), attemptStop.stopId(), medium,
                        attempt.resultCode(), "mô phỏng"});
            }
            boolean openRideUsed = false;
            for (SimRide ride : card.rides()) {
                StopRow origin = resolve(originKind(ride), ride.stopIndex(), legs, farPairs);
                // tblRide allows one OPEN ride per card (UX_tblRide_OneOpenPerMedium, V23): a second ride without alighting is closed 10 minutes later at its own stop.
                boolean closeNow = ride.alightOffsetSeconds() == null && openRideUsed;
                openRideUsed = openRideUsed || ride.alightOffsetSeconds() == null;
                Long alightOffset = closeNow ? Long.valueOf(ride.boardOffsetSeconds() + CLOSE_AFTER_SECONDS) : ride.alightOffsetSeconds();
                StopRow destination = closeNow ? origin
                        : alightOffset == null ? null : resolve(destinationKind(ride), ride.stopIndex(), legs, farPairs);
                int organization = organizationByRoute.computeIfAbsent(origin.routeId(), this::organizationOf);
                OffsetDateTime boarded = start.plusSeconds(ride.boardOffsetSeconds());
                rides.add(new Object[] {LedgerBusinessDate.of(boarded.toInstant()), medium, origin.routeId(), origin.variantId(), organization,
                        origin.modeId(), origin.stopId(), destination == null ? null : destination.stopId(), Timestamp.from(boarded.toInstant()),
                        destination == null ? null : Timestamp.from(start.plusSeconds(alightOffset).toInstant()),
                        destination == null ? "OPEN" : "COMPLETED"});
            }
            labels.add(AiLabel.builder().subjectType("FARE_MEDIUM").subjectId(medium.toString()).label((short) (card.fraud() ? 1 : 0))
                    .labelSource("SIMULATED").modeId(mode.modeId()).labeledAt(OffsetDateTime.now(clock)).createdBy(actor).updatedBy(actor).build());
        }
        jdbcTemplate.batchUpdate("insert into tblFareMedium (FareMediumId, MediumType, TokenHash, TokenLast4, Status, IssuedAt, CreatedBy, UpdatedBy) "
                + "values (?, 'PAPER_QR_TICKET', ?, ?, 'ACTIVE', ?, ?, ?)", media);
        jdbcTemplate.batchUpdate("insert into tblTapEvent (BusinessDate, DeviceId, DeviceSeq, TappedAt, ReceivedAt, IsOffline, TapType, FareMediumId, "
                + "StopId, RouteVariantId, ResultCode) values (?, ?, ?, ?, ?, false, ?, ?, ?, ?, 'ALLOW')", taps);
        jdbcTemplate.batchUpdate("insert into tblTapAttempt (BusinessDate, AttemptedAt, DeviceId, DeviceSeq, TapType, RouteId, StopId, FareMediumId, "
                + "ResultCode, DenyReason) values (?, ?, ?, ?, 'IN', ?, ?, ?, ?, ?)", attempts);
        jdbcTemplate.batchUpdate("insert into tblRide (BusinessDate, FareMediumId, CoverageType, RouteId, RouteVariantId, OrganizationId, ModeId, "
                + "OriginStopId, DestinationStopId, BoardedAt, AlightedAt, ExitInferred, Status, FareStatus, MatchingVersion) "
                + "values (?, ?, 'UNPAID', ?, ?, ?, ?, ?, ?, ?, ?, false, ?, 'PENDING', 1)", rides);
        aiLabelRepository.saveAll(labels);
        systemLogService.log("GuardSimulationService", "generate", "INFO", "created " + properties.simNormalCards() + " normal and "
                + properties.simFraudCards() + " fraud simulated " + mode + " cards, seed " + seed + ", by " + actor);
        return new SimulationResponse(mode.name(), properties.simNormalCards(), properties.simFraudCards(), seed, false);
    }

    // Ride legs on one variant and far pairs of stops on two variants, read from the seeded network. Source: docs/database/02 §4.8.
    // Only the stops of routes of the given mode; with no far pair across two variants (one metro line) the two ends of a variant serve.
    private void loadNetwork(GuardMode mode, List<Leg> legs, List<Leg> farPairs) {
        Map<Integer, List<StopRow>> byVariant = new HashMap<>();
        jdbcTemplate.query("select rvs.RouteVariantId, rv.RouteId, r.ModeId, s.StopId, s.Latitude, s.Longitude, rvs.CumulativeDistanceM "
                + "from tblRouteVariantStop rvs join tblRouteVariant rv on rv.RouteVariantId = rvs.RouteVariantId "
                + "join tblRoute r on r.RouteId = rv.RouteId join tblStop s on s.StopId = rvs.StopId order by rvs.RouteVariantId, rvs.SeqNo",
                rs -> {
                    if (rs.getShort("ModeId") != mode.modeId()) {
                        return;
                    }
                    byVariant.computeIfAbsent(rs.getInt("RouteVariantId"), k -> new ArrayList<>()).add(new StopRow(rs.getInt("StopId"),
                            rs.getInt("RouteVariantId"), rs.getInt("RouteId"), rs.getShort("ModeId"), rs.getDouble("Latitude"),
                            rs.getDouble("Longitude"), rs.getInt("CumulativeDistanceM")));
                });
        List<List<StopRow>> variants = byVariant.values().stream().filter(v -> v.size() >= 3).toList();
        for (List<StopRow> variant : variants) {
            addLeg(legs, variant.get(0), variant.get(variant.size() / 2));
            addLeg(legs, variant.get(variant.size() / 4), variant.get(variant.size() * 3 / 4));
            if (legs.size() >= MAX_LEGS) {
                break;
            }
        }
        for (int i = 0; i < variants.size() && farPairs.size() < MAX_FAR_PAIRS; i++) {
            for (int j = i + 1; j < variants.size() && farPairs.size() < MAX_FAR_PAIRS; j++) {
                StopRow a = variants.get(i).get(variants.get(i).size() / 2);
                StopRow b = variants.get(j).get(variants.get(j).size() / 2);
                if (GpsStopMatcher.haversineMetres(a.lat(), a.lon(), b.lat(), b.lon()) >= FAR_MIN_METRES) {
                    farPairs.add(new Leg(a, b));
                }
            }
        }
        for (int i = 0; i < variants.size() && farPairs.isEmpty(); i++) {
            addFarPairWithinVariant(farPairs, variants.get(i).get(0), variants.get(i).get(variants.get(i).size() - 1));
        }
    }

    private static void addFarPairWithinVariant(List<Leg> farPairs, StopRow first, StopRow last) {
        if (first.stopId() != last.stopId() && Math.abs(last.cumulativeM() - first.cumulativeM()) >= FAR_MIN_METRES) {
            farPairs.add(new Leg(first, last));
        }
    }

    private static void addLeg(List<Leg> legs, StopRow from, StopRow to) {
        if (from.stopId() != to.stopId() && Math.abs(to.cumulativeM() - from.cumulativeM()) >= 800) {
            legs.add(new Leg(from, to));
        }
    }

    // LEG_FROM and LEG_TO map to the two stops of a leg, FAR_FROM and FAR_TO to the two stops of a far pair.
    private static StopRow resolve(String kind, int index, List<Leg> legs, List<Leg> farPairs) {
        return switch (kind) {
            case "LEG_FROM" -> legs.get(index).from();
            case "LEG_TO" -> legs.get(index).to();
            case "FAR_FROM" -> farPairs.get(index).from();
            case "FAR_TO" -> farPairs.get(index).to();
            default -> throw new AppException(ErrorCode.AI_GUARD_NO_NETWORK);
        };
    }

    private static String originKind(SimRide ride) {
        return switch (ride.stopKind()) {
            case "LEG" -> "LEG_FROM";
            case "FAR" -> "FAR_FROM";
            default -> ride.stopKind();
        };
    }

    private static String destinationKind(SimRide ride) {
        return switch (ride.stopKind()) {
            case "LEG" -> "LEG_TO";
            case "FAR" -> "FAR_TO";
            default -> ride.stopKind();
        };
    }

    // The operator with the biggest share on the route today (tblRouteOperator); any one when none is current.
    private int organizationOf(int routeId) {
        List<Integer> orgs = jdbcTemplate.query("select OrganizationId from tblRouteOperator where RouteId = ? order by ShareRatio desc limit 1",
                (rs, n) -> rs.getInt(1), routeId);
        if (orgs.isEmpty()) {
            throw new AppException(ErrorCode.AI_GUARD_NO_NETWORK);
        }
        return orgs.get(0);
    }

    private static byte[] hash(String text) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
