package vn.unipass.service.impl;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.clearing.FreeTicketMonthFigures;
import vn.unipass.domain.clearing.Ring1RideFare;
import vn.unipass.domain.clearing.SubsidyLine;
import vn.unipass.domain.clearing.SubsidyRiderTotals;
import vn.unipass.domain.clearing.SubsidyRouteGroup;
import vn.unipass.entity.FreeTicketAllocationLine;
import vn.unipass.entity.FreeTicketMonthlyCalc;
import vn.unipass.entity.Ring1SubsidyCalc;
import vn.unipass.entity.Ring1SubsidyLine;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SubsidyCalcStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.FreeTicketAllocationLineRepository;
import vn.unipass.repository.FreeTicketMonthlyCalcRepository;
import vn.unipass.repository.Ring1SubsidyCalcRepository;
import vn.unipass.repository.Ring1SubsidyLineRepository;
import vn.unipass.repository.SubsidyJdbcRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FreeTicketSubsidy;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.DtiAllocationCalculator;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteWeight;
import vn.unipass.service.calculator.FreeTicketRevenueCalculator;
import vn.unipass.service.calculator.Ring1SubsidyCalculator;

/**
 * The real FreeTicketSubsidy of module Thu: calculates the state-paid revenue of one calendar month from finished rides and writes
 * the four calculation tables. Money is integer VND; the free-ticket total is split over routes by DTi weight with the
 * largest-remainder rule, the Ring 1 amount of a route is the sum of the electronic fares of its waived rides.
 * Source: .vibe/UNI-99/SPECS.md Q1–Q16; QĐ 3316 mục 3.3; NQ 68/2026/NQ-HĐND Điều 8 khoản 1; docs/database/08-revenue-clearing.md §4.5, §4.6.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FreeTicketSubsidyImpl implements FreeTicketSubsidy {

    private static final String SERVICE = "FreeTicketSubsidy";
    private static final String COHORT = "MULTI_MONTH_ALL_USERS";
    private static final String FREE_FORMULA = "FREE_QD3316_2025_v1";
    private static final String RING1_FORMULA = "RING1_NQ68_2026_v1";

    SubsidyJdbcRepository subsidyJdbcRepository;
    FreeTicketMonthlyCalcRepository freeTicketMonthlyCalcRepository;
    FreeTicketAllocationLineRepository freeTicketAllocationLineRepository;
    Ring1SubsidyCalcRepository ring1SubsidyCalcRepository;
    Ring1SubsidyLineRepository ring1SubsidyLineRepository;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;

    // Voids the live calculations of the month, then calculates both kinds again (Q11).
    @Override
    @Transactional
    public List<SubsidyLine> subsidyForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd) {
        YearMonth month = YearMonth.from(periodStart);
        if (!periodStart.equals(month.atDay(1)) || !periodEnd.equals(month.atEndOfMonth())) {
            log.warn("[FreeTicketSubsidy.subsidyForRun] Period {}..{} is not one calendar month", periodStart, periodEnd);
            throw new AppException(ErrorCode.SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED);
        }
        UUID actor = currentUserService.currentUserId();
        voidLiveCalculations(periodStart, actor);

        List<SubsidyLine> lines = new ArrayList<>();
        long freeTotal = calculateFreeTickets(settlementRunId, periodStart, periodEnd, actor, lines);
        long ring1Total = calculateRing1(settlementRunId, periodStart, periodEnd, actor, lines);
        log.info("[FreeTicketSubsidy.subsidyForRun] Run {} month {}: free tickets {} VND, Ring 1 {} VND, {} lines",
                settlementRunId, month, freeTotal, ring1Total, lines.size());
        systemLogService.log(SERVICE, "subsidyForRun", "INFO", "run=" + settlementRunId + " month=" + month
                + " free=" + freeTotal + " ring1=" + ring1Total + " lines=" + lines.size());
        return lines;
    }

    // Gives back the calculations a voided run took, so the month can be calculated again (Q11).
    @Override
    @Transactional
    public int voidForRun(UUID settlementRunId) {
        UUID actor = currentUserService.currentUserId();
        List<FreeTicketMonthlyCalc> free = freeTicketMonthlyCalcRepository
                .findBySettlementRunIdAndStatus(settlementRunId, SubsidyCalcStatus.CALCULATED);
        List<Ring1SubsidyCalc> ring1 = ring1SubsidyCalcRepository
                .findBySettlementRunIdAndStatus(settlementRunId, SubsidyCalcStatus.CALCULATED);
        free.forEach(calc -> markVoid(calc, actor));
        ring1.forEach(calc -> markVoid(calc, actor));
        freeTicketMonthlyCalcRepository.saveAllAndFlush(free);
        ring1SubsidyCalcRepository.saveAllAndFlush(ring1);
        return free.size() + ring1.size();
    }

    private void voidLiveCalculations(LocalDate periodMonth, UUID actor) {
        List<FreeTicketMonthlyCalc> free = freeTicketMonthlyCalcRepository
                .findByPeriodMonthAndStatus(periodMonth, SubsidyCalcStatus.CALCULATED);
        List<Ring1SubsidyCalc> ring1 = ring1SubsidyCalcRepository
                .findByPeriodMonthAndStatus(periodMonth, SubsidyCalcStatus.CALCULATED);
        free.forEach(calc -> markVoid(calc, actor));
        ring1.forEach(calc -> markVoid(calc, actor));
        freeTicketMonthlyCalcRepository.saveAllAndFlush(free);
        ring1SubsidyCalcRepository.saveAllAndFlush(ring1);
    }

    private static void markVoid(FreeTicketMonthlyCalc calc, UUID actor) {
        calc.setStatus(SubsidyCalcStatus.VOID);
        calc.setUpdatedBy(actor);
    }

    private static void markVoid(Ring1SubsidyCalc calc, UUID actor) {
        calc.setStatus(SubsidyCalcStatus.VOID);
        calc.setUpdatedBy(actor);
    }

    // The free-entitlement riders: figures of the month, one row, one allocation line per route, one subsidy line per route above 0.
    private long calculateFreeTickets(UUID runId, LocalDate from, LocalDate to, UUID actor, List<SubsidyLine> lines) {
        SubsidyRiderTotals free = subsidyJdbcRepository.freeRiderTotals(from, to);
        SubsidyRiderTotals monthPass = subsidyJdbcRepository.monthPassRiderTotals(from, to);
        Long price = subsidyJdbcRepository.priorityMonthPriceVnd(from).orElse(null);
        if (price == null && free.persons() > 0) {
            throw new AppException(ErrorCode.FREE_SUBSIDY_PRICE_MISSING);
        }
        FreeTicketMonthFigures figures = FreeTicketRevenueCalculator.calculate(free.distanceM(), free.persons(),
                monthPass.distanceM(), monthPass.persons(), price == null ? 0L : price);

        UUID calcId = UUID.randomUUID();
        freeTicketMonthlyCalcRepository.saveAndFlush(FreeTicketMonthlyCalc.builder()
                .freeTicketMonthlyCalcId(calcId)
                .periodMonth(from)
                .cohortDefinition(COHORT)
                .totalDistanceFreeM(figures.totalDistanceFreeM())
                .totalDistanceMonthPassM(figures.totalDistanceMonthPassM())
                .monthPassPersonsCount(figures.monthPassPersons())
                .avgDistanceFreeM(figures.avgDistanceFreeM())
                .avgDistanceMonthPassM(figures.avgDistanceMonthPassM())
                .avgPriorityMonthPriceVnd(figures.priorityPriceVnd())
                .imputedValuePerTicketVnd(figures.valuePerTicketVnd())
                .activeFreeTicketsCount(figures.freePersons())
                .totalImputedRevenueVnd(figures.totalVnd())
                .formulaVersion(FREE_FORMULA)
                .status(SubsidyCalcStatus.CALCULATED)
                .settlementRunId(runId)
                .createdBy(actor)
                .updatedBy(actor)
                .build());
        if (figures.totalVnd() == 0) {
            return 0L;
        }

        // Split by the DTi weight of the free rides of each (route, organization). splitByWeight keys by an int and sorts by it, so
        // the position in the ordered group list stands in for the route id and the result comes back in the same order (Q9).
        List<SubsidyRouteGroup> groups = subsidyJdbcRepository.freeRidesByRoute(from, to);
        List<RouteWeight> weights = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            weights.add(new RouteWeight(i, groups.get(i).weightMilli()));
        }
        List<RouteShare> shares = DtiAllocationCalculator.splitByWeight(figures.totalVnd(), weights);
        List<FreeTicketAllocationLine> allocationLines = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            SubsidyRouteGroup group = groups.get(i);
            long amount = shares.get(i).amountVnd();
            allocationLines.add(FreeTicketAllocationLine.builder()
                    .freeTicketMonthlyCalcId(calcId)
                    .routeId(group.routeId())
                    .organizationId(group.organizationId())
                    .boardingsCount(group.boardings())
                    .totalDistanceM(group.distanceM())
                    .weightMilli(group.weightMilli())
                    .allocatedAmountVnd(amount)
                    .build());
            if (amount > 0) {
                lines.add(new SubsidyLine(group.organizationId(), group.routeId(), RevenueClass.FREE_IMPUTED, amount, calcId, null));
            }
        }
        freeTicketAllocationLineRepository.saveAllAndFlush(allocationLines);
        return figures.totalVnd();
    }

    // The Ring 1 waived bus rides: the electronic fare of each finished ride, summed per (route, organization) (Q3a).
    private long calculateRing1(UUID runId, LocalDate from, LocalDate to, UUID actor, List<SubsidyLine> lines) {
        record GroupKey(int organizationId, int routeId) { }
        record GroupSum(int rides, long distanceM, long amountVnd) { }

        List<Ring1RideFare> rides = subsidyJdbcRepository.ring1WaivedRides(from, to);
        Map<GroupKey, GroupSum> groups = new LinkedHashMap<>();
        long totalVnd = 0L;
        long totalDistanceM = 0L;
        for (Ring1RideFare ride : rides) {
            long amount = Ring1SubsidyCalculator.rideSubsidyVnd(ride.baseFareVnd(), ride.perKmVnd(), ride.distanceM());
            groups.merge(new GroupKey(ride.organizationId(), ride.routeId()), new GroupSum(1, ride.distanceM(), amount),
                    (a, b) -> new GroupSum(a.rides() + b.rides(), a.distanceM() + b.distanceM(), Math.addExact(a.amountVnd(), b.amountVnd())));
            totalVnd = Math.addExact(totalVnd, amount);
            totalDistanceM += ride.distanceM();
        }

        UUID calcId = UUID.randomUUID();
        ring1SubsidyCalcRepository.saveAndFlush(Ring1SubsidyCalc.builder()
                .ring1SubsidyCalcId(calcId)
                .periodMonth(from)
                .ridesCount(rides.size())
                .totalDistanceM(totalDistanceM)
                .totalSubsidyVnd(totalVnd)
                .openRidesExcludedCount(subsidyJdbcRepository.openRing1Boardings(from, to))
                .formulaVersion(RING1_FORMULA)
                .status(SubsidyCalcStatus.CALCULATED)
                .settlementRunId(runId)
                .createdBy(actor)
                .updatedBy(actor)
                .build());

        List<Ring1SubsidyLine> subsidyLines = new ArrayList<>();
        groups.forEach((key, sum) -> {
            subsidyLines.add(Ring1SubsidyLine.builder()
                    .ring1SubsidyCalcId(calcId)
                    .routeId(key.routeId())
                    .organizationId(key.organizationId())
                    .ridesCount(sum.rides())
                    .totalDistanceM(sum.distanceM())
                    .allocatedAmountVnd(sum.amountVnd())
                    .build());
            if (sum.amountVnd() > 0) {
                lines.add(new SubsidyLine(key.organizationId(), key.routeId(), RevenueClass.RING1_SUBSIDY, sum.amountVnd(), null, calcId));
            }
        });
        ring1SubsidyLineRepository.saveAllAndFlush(subsidyLines);
        return totalVnd;
    }
}
