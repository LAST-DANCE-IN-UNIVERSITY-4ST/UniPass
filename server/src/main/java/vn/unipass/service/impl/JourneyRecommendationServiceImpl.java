package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.JourneyProperties;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.journey.JourneyComparison;
import vn.unipass.domain.journey.JourneyEndpoint;
import vn.unipass.domain.journey.JourneyQuerySnapshot;
import vn.unipass.domain.journey.JourneyRecommendation;
import vn.unipass.domain.journey.PricedJourney;
import vn.unipass.domain.journey.RankCandidate;
import vn.unipass.domain.journey.RankOutcome;
import vn.unipass.domain.journey.RankProfile;
import vn.unipass.domain.journey.RankedCandidate;
import vn.unipass.domain.journey.PricedLeg;
import vn.unipass.domain.journey.PricedLegStop;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.request.journey.JourneyPointRequest;
import vn.unipass.dto.request.journey.JourneyRecommendRequest;
import vn.unipass.dto.response.journey.JourneyRecommendResponse;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.enums.JourneyEmptyReason;
import vn.unipass.enums.JourneyLegMode;
import vn.unipass.enums.JourneyPriority;
import vn.unipass.enums.JourneyRankingMode;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.TransportMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.JourneyMapper;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.EntitlementService;
import vn.unipass.service.FareService;
import vn.unipass.service.JourneyRankingClient;
import vn.unipass.service.JourneyRecommendationService;
import vn.unipass.service.PassengerAccountService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TicketLifecycle;
import vn.unipass.service.WalletService;
import vn.unipass.service.calculator.GpsStopMatcher;
import vn.unipass.service.calculator.JourneyGuideBuilder;
import vn.unipass.service.calculator.JourneyParetoFilter;
import vn.unipass.service.calculator.JourneyPlanner;
import vn.unipass.service.calculator.JourneyScoreCalculator;
import vn.unipass.service.calculator.NearbyStopFinder;
import vn.unipass.service.calculator.Ring1WaiverCalculator;
import vn.unipass.service.calculator.journey.GuideStep;
import vn.unipass.service.calculator.journey.JourneyNetwork;
import vn.unipass.service.calculator.journey.NearbyStop;
import vn.unipass.service.calculator.journey.PlannerParams;
import vn.unipass.service.calculator.journey.PlannerRoute;
import vn.unipass.service.calculator.journey.PlannerRouteStop;
import vn.unipass.service.calculator.journey.PlannerStop;
import vn.unipass.service.calculator.journey.RawJourney;
import vn.unipass.service.calculator.journey.RawLeg;

/**
 * Orchestrates one journey recommendation: resolve both ends, find nearby stops, plan, price with the fare service, filter,
 * rank, guide. Reads only; the fare formula lives in the fare service. Source: .vibe/UNI-91/SPECS.md §1, Q1–Q23.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JourneyRecommendationServiceImpl implements JourneyRecommendationService {

    private static final String ACTIVE = "ACTIVE";
    private static final String METRO_KIND = "METRO_LINE";
    private static final String TOURIST_KIND = "BUS_TOURIST";
    private static final String FALLBACK_RULE = "FALLBACK_RULE";

    JourneyProperties properties;
    StopRepository stopRepository;
    RouteRepository routeRepository;
    RouteVariantRepository routeVariantRepository;
    RouteVariantStopRepository routeVariantStopRepository;
    FareService fareService;
    PassengerAccountService passengerAccountService;
    TicketLifecycle ticketLifecycle;
    WalletService walletService;
    JourneyMapper journeyMapper;
    CurrentUserService currentUserService;
    EntitlementService entitlementService;
    JourneyResultSigner journeyResultSigner;
    JourneyRankingClient journeyRankingClient;
    SystemLogService systemLogService;
    Clock clock;

    /** The network on one day: active stops, valid route variants and the route rows the fare rules need. */
    private record Snapshot(Map<Integer, Stop> stopById, Map<Integer, Route> routeById, List<PlannerStop> servedStops,
                            JourneyNetwork network) {
    }

    /** A resolved journey end. The stop id is set only for a STOP point. */
    private record Resolved(String label, double latitude, double longitude, Integer stopId) {
    }

    /** The ordered journeys and who ordered them: the AI model code and version, or FALLBACK_RULE (SPECS 1.24). */
    private record Ranking(List<PricedJourney> journeys, String model, String version, List<JourneyQuerySnapshot.Shown> shown) {
    }

    /** A journey with its fare, totals and score, before ranking. */
    private record Candidate(RawJourney raw, List<PricedLeg> legs, long fareVnd, long standardFareVnd, long score,
                             boolean farWalk) {
    }

    // One read-only recommendation: ends, nearby stops, plan, price, Pareto, rank, guide (SPECS 1.1–1.15).
    @Override
    @Transactional(readOnly = true)
    public JourneyRecommendResponse recommend(JourneyRecommendRequest request) {
        OffsetDateTime departAt = request.getDepartAt() != null ? request.getDepartAt() : OffsetDateTime.now(clock);
        LocalDate day = departAt.atZoneSameInstant(LedgerBusinessDate.VIETNAM).toLocalDate();
        JourneyPriority priority = request.getPriority() != null ? request.getPriority() : JourneyPriority.BALANCED;
        log.info("[JourneyRecommendationService.recommend] originType={}, destinationType={}, day={}, priority={}",
                request.getOrigin().getType(), request.getDestination().getType(), day, priority);

        Snapshot snapshot = loadSnapshot(day);
        Resolved origin = resolve(request.getOrigin(), snapshot);
        Resolved destination = resolve(request.getDestination(), snapshot);
        rejectSamePoint(origin, destination);

        Optional<UUID> accountId = passengerAccountService.findMyOpenAccountId();
        boolean hasPass = accountId.map(id -> ticketLifecycle.hasUsablePassReadOnly(id, departAt)).orElse(false);
        Long balanceVnd = accountId.map(this::readBalance).orElse(null);
        Optional<UUID> loggedInUser = currentUserService.currentUser().map(AuthenticatedUser::userAccountId);
        List<String> entitlements = loggedInUser.map(id -> entitlementService.activeEntitlementCodes(id, day)).orElse(List.of());
        boolean lowWallet = balanceVnd != null && balanceVnd < properties.lowWalletVnd();

        List<NearbyStop> access = nearby(request.getOrigin(), origin, snapshot);
        List<NearbyStop> egress = nearby(request.getDestination(), destination, snapshot);
        JourneyEmptyReason emptyReason = JourneyEmptyReason.NONE;
        List<PricedJourney> journeys = List.of();
        String rankingModel = FALLBACK_RULE;
        String rankingModelVersion = "";
        List<JourneyQuerySnapshot.Shown> shown = List.of();
        if (access.isEmpty()) {
            emptyReason = JourneyEmptyReason.NO_NEARBY_ORIGIN_STOP;
        } else if (egress.isEmpty()) {
            emptyReason = JourneyEmptyReason.NO_NEARBY_DESTINATION_STOP;
        } else {
            PlannerParams params = new PlannerParams(properties.maxTransfers(), properties.busKmh(), properties.metroKmh(),
                    properties.busHeadwayMin(), properties.metroHeadwayMin());
            List<RawJourney> raws = JourneyPlanner.plan(snapshot.network(), params, access, egress);
            Ranking ranking = rank(raws, snapshot, origin, destination, day, priority, hasPass, lowWallet, balanceVnd, entitlements);
            journeys = ranking.journeys();
            rankingModel = ranking.model();
            rankingModelVersion = ranking.version();
            shown = ranking.shown();
            if (journeys.isEmpty()) {
                emptyReason = JourneyEmptyReason.NOT_CONNECTED;
            }
        }
        // Types and counts only: the coordinates of "my location" are never written (SPECS Q8).
        systemLogService.log("JourneyRecommendationService", "recommend", "INFO",
                "originType=" + request.getOrigin().getType() + ", destinationType=" + request.getDestination().getType()
                        + ", priority=" + priority + ", hasPass=" + hasPass + ", journeys=" + journeys.size()
                        + ", ranking=" + rankingModel
                        + ", empty=" + emptyReason);
        log.info("[JourneyRecommendationService.recommend] journeys={}, emptyReason={}", journeys.size(), emptyReason);
        // Only a logged-in passenger can open a journey into the dataset, and only a search that showed journeys (SPECS 1.49, 1.52).
        String queryId = null;
        String resultToken = null;
        if (loggedInUser.isPresent() && !shown.isEmpty()) {
            queryId = UUID.randomUUID().toString();
            resultToken = journeyResultSigner.sign(new JourneyQuerySnapshot(queryId, OffsetDateTime.now(clock), priority.name(),
                    hasPass, lowWallet, entitlements, datasetModelCode(rankingModel),
                    rankingModelVersion, FALLBACK_RULE.equals(rankingModel) ? FALLBACK_RULE : "MODEL", shown));
        }
        return journeyMapper.toResponse(new JourneyRecommendation(departAt, toEndpoint(origin), toEndpoint(destination),
                priority, hasPass, lowWallet, emptyReason, journeys, rankingModel, rankingModelVersion, queryId, resultToken));
    }

    // Loads stops, routes, valid variants and their stops with one query each, then builds the planner network (D11).
    private Snapshot loadSnapshot(LocalDate day) {
        Map<Integer, Stop> stopById = stopRepository.findByStatusOrderByStopId(ACTIVE).stream()
                .collect(Collectors.toMap(Stop::getStopId, s -> s, (a, b) -> a, HashMap::new));
        Map<Integer, Route> routeById = routeRepository.findByStatusOrderByRouteId(ACTIVE).stream()
                .collect(Collectors.toMap(Route::getRouteId, r -> r, (a, b) -> a, HashMap::new));
        List<RouteVariant> variants = routeVariantRepository.findValidOn(day).stream()
                .filter(v -> routeById.containsKey(v.getRouteId())).toList();
        Map<Integer, List<RouteVariantStop>> stopsByVariant = variants.isEmpty() ? Map.of()
                : routeVariantStopRepository.findByRouteVariantIdInOrderByRouteVariantIdAscSeqNoAsc(
                        variants.stream().map(RouteVariant::getRouteVariantId).toList()).stream()
                        .collect(Collectors.groupingBy(RouteVariantStop::getRouteVariantId));
        List<PlannerRoute> routes = new ArrayList<>();
        Set<Integer> served = new HashSet<>();
        for (RouteVariant variant : variants) {
            Route route = routeById.get(variant.getRouteId());
            List<PlannerRouteStop> stops = stopsByVariant.getOrDefault(variant.getRouteVariantId(), List.of()).stream()
                    .filter(link -> stopById.containsKey(link.getStopId()))
                    .map(link -> new PlannerRouteStop(link.getStopId(), link.getSeqNo(), link.getCumulativeDistanceM()))
                    .toList();
            if (stops.size() < 2) {
                continue;
            }
            stops.forEach(s -> served.add(s.stopId()));
            routes.add(new PlannerRoute(variant.getRouteVariantId(), route.getRouteId(), route.getRouteCode(),
                    route.getRouteName(), METRO_KIND.equals(route.getRouteKind()), stops));
        }
        List<PlannerStop> servedStops = stopById.values().stream()
                .filter(s -> served.contains(s.getStopId()))
                .sorted(Comparator.comparing(Stop::getStopId))
                .map(s -> new PlannerStop(s.getStopId(), s.getStopCode(), s.getStopName(), s.getLatitude().doubleValue(),
                        s.getLongitude().doubleValue()))
                .toList();
        JourneyNetwork network = JourneyNetwork.of(servedStops, routes, properties.transferRadiusM(),
                properties.walkMPerMin());
        return new Snapshot(stopById, routeById, servedStops, network);
    }

    // Turns a request point into a label and coordinates; a missing field or unknown id is a 400 or 404 (D1).
    private Resolved resolve(JourneyPointRequest point, Snapshot snapshot) {
        switch (point.getType()) {
            case STOP -> {
                if (point.getStopId() == null) {
                    throw new AppException(ErrorCode.JOURNEY_POINT_INVALID);
                }
                Stop stop = snapshot.stopById().get(point.getStopId());
                if (stop == null) {
                    throw new AppException(ErrorCode.JOURNEY_STOP_NOT_FOUND);
                }
                return new Resolved(stop.getStopName(), stop.getLatitude().doubleValue(), stop.getLongitude().doubleValue(),
                        stop.getStopId());
            }
            case COORDINATE -> {
                if (point.getLatitude() == null || point.getLongitude() == null) {
                    throw new AppException(ErrorCode.JOURNEY_POINT_INVALID);
                }
                return new Resolved(String.format("%.5f, %.5f", point.getLatitude(), point.getLongitude()),
                        point.getLatitude(), point.getLongitude(), null);
            }
            default -> throw new AppException(ErrorCode.JOURNEY_POINT_INVALID);
        }
    }

    // The same stop, or two points no apart, cannot be a journey (D4).
    private void rejectSamePoint(Resolved origin, Resolved destination) {
        boolean sameStop = origin.stopId() != null && origin.stopId().equals(destination.stopId());
        boolean sameSpot = GpsStopMatcher.haversineMetres(origin.latitude(), origin.longitude(), destination.latitude(),
                destination.longitude()) == 0;
        if (sameStop || sameSpot) {
            log.warn("[JourneyRecommendationService.recommend] origin and destination are the same point");
            throw new AppException(ErrorCode.JOURNEY_SAME_POINT);
        }
    }

    // A STOP point uses that stop alone with no walk; others use the nearest stops (D1, SPECS 1.2).
    private List<NearbyStop> nearby(JourneyPointRequest point, Resolved resolved, Snapshot snapshot) {
        if (resolved.stopId() != null) {
            Stop stop = snapshot.stopById().get(resolved.stopId());
            return List.of(new NearbyStop(stop.getStopId(), stop.getStopCode(), 0, 0));
        }
        return NearbyStopFinder.find(resolved.latitude(), resolved.longitude(), snapshot.servedStops(),
                properties.searchRadius1M(), properties.searchRadius2M(), properties.maxNearbyStops(),
                properties.walkMPerMin());
    }

    // Reads the wallet balance without writing; null when it cannot be read, so the wallet counts as not low (SPECS Q18).
    private Long readBalance(UUID accountId) {
        try {
            return walletService.getBalance(accountId).getBalanceVnd();
        } catch (AppException e) {
            log.warn("[JourneyRecommendationService.readBalance] balance not readable: {}", e.getErrorCode());
            return null;
        }
    }

    // Prices each journey, keeps the non-dominated ones, ranks by score and returns the best few (SPECS 1.14, Q13, Q16).
    private Ranking rank(List<RawJourney> raws, Snapshot snapshot, Resolved origin, Resolved destination,
                                     LocalDate day, JourneyPriority priority, boolean hasPass, boolean lowWallet,
                                     Long balanceVnd, List<String> entitlements) {
        Map<String, Long> fareCache = new HashMap<>();
        JourneyScoreCalculator.Weights weights = new JourneyScoreCalculator.Weights(properties.weightInVehicle(),
                properties.weightWait(), properties.weightWalk(), properties.weightTransfer(),
                properties.weightCostPerVnd(), properties.lowWalletCostPct());
        int priorityPct = switch (priority) {
            case FASTEST -> properties.priorityFastestPct();
            case BALANCED -> properties.priorityBalancedPct();
            case SAVER -> properties.prioritySaverPct();
        };
        List<Candidate> candidates = new ArrayList<>();
        for (RawJourney raw : raws) {
            candidates.add(price(raw, snapshot, origin, destination, day, hasPass, fareCache, weights, priorityPct, lowWallet));
        }
        List<Candidate> nonDominated = JourneyParetoFilter.filter(candidates, c -> c.raw().totalMinutes(), Candidate::fareVnd,
                c -> c.raw().transfers());
        List<Candidate> shortlist = nonDominated.stream()
                .sorted(Comparator.comparingLong(Candidate::score)
                        .thenComparingInt(c -> c.raw().totalMinutes())
                        .thenComparingLong(Candidate::fareVnd)
                        .thenComparingInt(c -> c.raw().transfers()))
                .limit(properties.maxCandidates())
                .toList();
        Map<Candidate, RankedCandidate> rankedBy = new IdentityHashMap<>();
        RankOutcome outcome = askModel(shortlist, priority, hasPass, lowWallet, entitlements);
        List<Candidate> ordered = (outcome == null ? shortlist : reorder(shortlist, outcome, rankedBy)).stream()
                .limit(properties.maxResults())
                .toList();
        List<PricedJourney> result = new ArrayList<>();
        List<JourneyQuerySnapshot.Shown> shown = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            Candidate c = ordered.get(i);
            JourneyComparison comparison = null;
            if (i == 0 && ordered.size() >= 2) {
                Candidate second = ordered.get(1);
                comparison = new JourneyComparison(second.raw().totalMinutes() - c.raw().totalMinutes(),
                        second.fareVnd() - c.fareVnd(), second.raw().transfers() - c.raw().transfers());
            }
            List<GuideStep> guide = JourneyGuideBuilder.build(c.raw(), snapshot.network());
            int totalDistanceM = c.raw().legs().stream().mapToInt(RawLeg::distanceM).sum();
            result.add(new PricedJourney(i + 1, i == 0, c.raw().totalMinutes(), c.raw().transfers(), c.fareVnd(),
                    c.standardFareVnd(), totalDistanceM, c.raw().walkMetres(), c.farWalk(),
                    balanceVnd != null && balanceVnd < c.fareVnd(), c.legs(), guide, comparison,
                    rankedBy.containsKey(c) ? rankedBy.get(c).contrib() : Map.of(),
                    rankedBy.containsKey(c) ? rankedBy.get(c).probability() : null));
            shown.add(shownOf(c, i + 1, rankedBy.containsKey(c) ? rankedBy.get(c).probability() : null));
        }
        return outcome == null ? new Ranking(result, FALLBACK_RULE, "", shown)
                : new Ranking(result, outcome.modelCode(), outcome.modelVersion(), shown);
    }

    // One shown journey as the dataset keeps it: features and routes (SPECS 1.49).
    private JourneyQuerySnapshot.Shown shownOf(Candidate c, int rank, Double probability) {
        String routes = c.legs().stream().filter(leg -> leg.mode() != JourneyLegMode.WALK).map(PricedLeg::routeCode)
                .collect(Collectors.joining("|"));
        return new JourneyQuerySnapshot.Shown(rank, rank, c.raw().inVehicleMinutes(),
                c.raw().waitMinutes(), c.raw().walkMinutes(), c.raw().transfers(), c.fareVnd(), probability, routes);
    }

    // The model code that goes into the dataset: empty for the rule, which keeps no model.
    private String datasetModelCode(String rankingModel) {
        return FALLBACK_RULE.equals(rankingModel) ? "" : rankingModel;
    }

    // Asks the AI service to order the shortlist when the mode is MODEL; null means the rule order stays (SPECS 1.24).
    private RankOutcome askModel(List<Candidate> shortlist, JourneyPriority priority, boolean hasPass, boolean lowWallet,
                                 List<String> entitlements) {
        if (properties.rankingMode() != JourneyRankingMode.MODEL || shortlist.isEmpty()) {
            return null;
        }
        List<RankCandidate> features = new ArrayList<>();
        for (int i = 0; i < shortlist.size(); i++) {
            Candidate c = shortlist.get(i);
            features.add(new RankCandidate("J" + (i + 1), c.raw().inVehicleMinutes(), c.raw().waitMinutes(),
                    c.raw().walkMinutes(), c.raw().transfers(), c.fareVnd()));
        }
        Optional<RankOutcome> answer = journeyRankingClient.rank(features, new RankProfile(priority, hasPass, lowWallet, entitlements));
        if (answer.isEmpty() || !coversEveryCandidate(answer.get(), features)) {
            if (answer.isPresent()) {
                log.warn("[JourneyRecommendationService.askModel] ranking answer does not match the candidates, the rule ranks");
                systemLogService.log("JourneyRecommendationService", "askModel", "WARN",
                        "ranking answer does not match the candidates, the rule ranked instead");
            }
            return null;
        }
        return answer.get();
    }

    // True when the answer names each candidate exactly once, so an order can be applied (SPECS 1.24).
    private boolean coversEveryCandidate(RankOutcome outcome, List<RankCandidate> features) {
        Set<String> sent = features.stream().map(RankCandidate::id).collect(Collectors.toSet());
        Set<String> got = outcome.ranking().stream().map(RankedCandidate::id).collect(Collectors.toSet());
        return outcome.ranking().size() == features.size() && sent.equals(got);
    }

    // Puts the shortlist in the order the model returned and remembers each journey's factor shares (SPECS 1.22, 1.26).
    private List<Candidate> reorder(List<Candidate> shortlist, RankOutcome outcome, Map<Candidate, RankedCandidate> rankedBy) {
        List<Candidate> ordered = new ArrayList<>();
        for (RankedCandidate ranked : outcome.ranking()) {
            Candidate c = shortlist.get(Integer.parseInt(ranked.id().substring(1)) - 1);
            rankedBy.put(c, ranked);
            ordered.add(c);
        }
        return ordered;
    }

    // Prices the ride legs with the fare service, applies the Ring 1 waiver and the pass, and scores the journey (D6, D7).
    private Candidate price(RawJourney raw, Snapshot snapshot, Resolved origin, Resolved destination, LocalDate day,
                            boolean hasPass, Map<String, Long> fareCache, JourneyScoreCalculator.Weights weights,
                            int priorityPct, boolean lowWallet) {
        List<PricedLeg> legs = new ArrayList<>();
        long fare = 0;
        long standard = 0;
        boolean farWalk = false;
        for (RawLeg leg : raw.legs()) {
            if (leg.kind() == RawLeg.Kind.RIDE) {
                PlannerRoute plannerRoute = snapshot.network().routeOfVariant(leg.routeVariantId());
                Route route = snapshot.routeById().get(plannerRoute.routeId());
                Stop from = snapshot.stopById().get(leg.fromStopId());
                Stop to = snapshot.stopById().get(leg.toStopId());
                boolean metro = plannerRoute.metro();
                long standardFare = standardFare(metro, leg.distanceM(), day, fareCache);
                boolean waived = !metro && Ring1WaiverCalculator.qualifiesForRing1Waiver(
                        Boolean.TRUE.equals(route.getIsSubsidized()), from.getZoneCode(), to.getZoneCode(), day,
                        TOURIST_KIND.equals(route.getRouteKind()));
                long payable = (waived || hasPass) ? 0 : standardFare;
                fare += payable;
                standard += standardFare;
                legs.add(new PricedLeg(metro ? JourneyLegMode.METRO : JourneyLegMode.BUS, route.getRouteCode(),
                        route.getRouteName(), from.getStopName(), to.getStopName(), from.getLatitude().doubleValue(),
                        from.getLongitude().doubleValue(), to.getLatitude().doubleValue(), to.getLongitude().doubleValue(),
                        leg.distanceM(), leg.minutes(), leg.waitMinutes(), leg.toSeqNo() - leg.fromSeqNo(), payable,
                        standardFare, waived, hasPass, false, passedStops(plannerRoute, leg, snapshot),
                        towardsName(plannerRoute, snapshot)));
            } else {
                boolean far = leg.distanceM() > properties.farWalkM();
                farWalk |= far;
                legs.add(walkLeg(leg, snapshot, origin, destination, far));
            }
        }
        long score = JourneyScoreCalculator.disutility(raw.inVehicleMinutes(), raw.waitMinutes(), raw.walkMinutes(),
                raw.transfers(), fare, priorityPct, lowWallet, weights);
        return new Candidate(raw, List.copyOf(legs), fare, standard, score, farWalk);
    }

    // The stops a ride passes from boarding to alighting, in order, so the map can draw the route (SPECS 1.20).
    private List<PricedLegStop> passedStops(PlannerRoute route, RawLeg leg, Snapshot snapshot) {
        return route.stops().stream()
                .filter(s -> s.seqNo() >= leg.fromSeqNo() && s.seqNo() <= leg.toSeqNo())
                .map(s -> snapshot.stopById().get(s.stopId()))
                .map(stop -> new PricedLegStop(stop.getStopName(), stop.getLatitude().doubleValue(),
                        stop.getLongitude().doubleValue()))
                .toList();
    }

    // The name of the last stop of the route direction, so the rider knows which vehicle to board (SPECS 1.20).
    private String towardsName(PlannerRoute route, Snapshot snapshot) {
        List<PlannerRouteStop> stops = route.stops();
        return snapshot.stopById().get(stops.get(stops.size() - 1).stopId()).getStopName();
    }

    // Quotes an electronic ride fare once per mode and distance; the formula stays in the fare service (SPECS 1.7).
    private long standardFare(boolean metro, int distanceM, LocalDate day, Map<String, Long> cache) {
        String key = (metro ? "M" : "B") + distanceM;
        return cache.computeIfAbsent(key, k -> fareService.calculateFare(FareQuoteRequest.builder()
                .transportMode(metro ? TransportMode.METRO : TransportMode.BUS)
                .paymentClass(PaymentClass.ELECTRONIC)
                .distanceMetres(distanceM)
                .onDate(day)
                .build()).getFareVnd());
    }

    // A walk leg: access from the start point, transfer between stops, egress to the end point; no fare (SPECS 1.5).
    private PricedLeg walkLeg(RawLeg leg, Snapshot snapshot, Resolved origin, Resolved destination, boolean far) {
        double fromLat = origin.latitude();
        double fromLon = origin.longitude();
        double toLat = destination.latitude();
        double toLon = destination.longitude();
        String fromName = "";
        String toName = "";
        if (leg.fromStopId() != RawLeg.POINT) {
            Stop from = snapshot.stopById().get(leg.fromStopId());
            fromLat = from.getLatitude().doubleValue();
            fromLon = from.getLongitude().doubleValue();
            fromName = from.getStopName();
        }
        if (leg.toStopId() != RawLeg.POINT) {
            Stop to = snapshot.stopById().get(leg.toStopId());
            toLat = to.getLatitude().doubleValue();
            toLon = to.getLongitude().doubleValue();
            toName = to.getStopName();
        }
        return new PricedLeg(JourneyLegMode.WALK, "", "", fromName, toName, fromLat, fromLon, toLat, toLon, leg.distanceM(),
                leg.minutes(), 0, 0, null, null, false, false, far, List.of(), "");
    }

    private JourneyEndpoint toEndpoint(Resolved resolved) {
        return new JourneyEndpoint(resolved.label(), resolved.latitude(), resolved.longitude());
    }
}
