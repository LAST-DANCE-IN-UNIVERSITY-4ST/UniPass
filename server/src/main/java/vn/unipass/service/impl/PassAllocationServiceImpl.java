package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.allocation.PassAllocationLineResponse;
import vn.unipass.dto.response.allocation.PassAllocationResponse;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.dto.response.allocation.TimePassForAllocation;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.entity.PassAllocation;
import vn.unipass.entity.PassAllocationLine;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.enums.PassAllocationStatus;
import vn.unipass.enums.TransportMode;
import vn.unipass.mapper.PassAllocationMapper;
import vn.unipass.repository.FareRuleRepository;
import vn.unipass.repository.PassAllocationLineRepository;
import vn.unipass.repository.PassAllocationRepository;
import vn.unipass.service.FareService;
import vn.unipass.service.PassAllocationService;
import vn.unipass.service.RideQuery;
import vn.unipass.service.SalesQuery;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.ConcessionRefundCalculator;
import vn.unipass.service.calculator.DtiAllocationCalculator;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthWindow;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.RouteWeight;

// The DTi allocation job and the PassAllocation interface for Kiên (UNI-32 §1.E). Source: 08-revenue-clearing.md §4.3, §4.4.
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassAllocationServiceImpl implements PassAllocationService {

    // Q14 answer, docs/database/08-revenue-clearing.md §4.3.
    private static final String FORMULA_VERSION = "DTI_QD3316_2025_v1";

    SalesQuery salesQuery;
    ObjectProvider<RideQuery> rideQueryProvider;
    FareService fareService;
    FareRuleRepository fareRuleRepository;
    PassAllocationRepository passAllocationRepository;
    PassAllocationLineRepository passAllocationLineRepository;
    PassAllocationMapper passAllocationMapper;
    SystemLogService systemLogService;
    Clock clock;

    @Override
    @Transactional
    public void allocateDueWindows(LocalDate asOf) {
        log.info("[PassAllocationService.allocateDueWindows] asOf={}", asOf);
        // Vietnam time, like every other business-day boundary in the codebase (review F4).
        OffsetDateTime activationCutoff = asOf.atTime(LocalTime.MAX).atZone(LedgerBusinessDate.VIETNAM).toOffsetDateTime();
        List<TimePassForAllocation> tickets = salesQuery.timePassesActivatedBy(activationCutoff);

        int windowsAllocated = 0;
        for (TimePassForAllocation ticket : tickets) {
            if (ticket.validityDays() <= 0) {
                log.warn("[PassAllocationService.allocateDueWindows] Ticket {} has validityDays={}, skipped",
                        ticket.passengerTicketId(), ticket.validityDays());
                continue;
            }
            List<MonthWindow> windows = DtiAllocationCalculator.monthlyWindows(
                    ticket.activatedAt().atZoneSameInstant(LedgerBusinessDate.VIETNAM).toOffsetDateTime(), ticket.validityDays());
            List<MonthShare> priceShares = DtiAllocationCalculator.splitByDays(ticket.pricePaidVnd(), windows);
            List<MonthShare> shares = netOfRefund(ticket, windows, priceShares);
            for (MonthShare share : shares) {
                if (share.windowEnd().isAfter(asOf)) {
                    continue;
                }
                if (passAllocationRepository.existsByPassengerTicketIdAndWindowStartAndWindowEndAndStatusNot(
                        ticket.passengerTicketId(), share.windowStart(), share.windowEnd(), PassAllocationStatus.VOID)) {
                    continue;
                }
                allocateWindow(ticket.passengerTicketId(), share);
                windowsAllocated++;
            }
        }
        systemLogService.log("PassAllocationService", "allocateDueWindows", "INFO",
                windowsAllocated + " window(s) allocated as of " + asOf);
        log.info("[PassAllocationService.allocateDueWindows] {} window(s) allocated", windowsAllocated);
    }

    // Takes each month's part of a concession refund off that month's share of the price, so a month allocated before the refund keeps
    // its amount. Source: .vibe/UNI-90/SPECS.md section 4c rules 4 and 5 (R12).
    private List<MonthShare> netOfRefund(TimePassForAllocation ticket, List<MonthWindow> windows, List<MonthShare> priceShares) {
        if (ticket.refunds().isEmpty()) {
            return priceShares;
        }
        long[] refundByWindow = new long[priceShares.size()];
        for (TimePassForAllocation.RefundPart part : ticket.refunds()) {
            List<MonthShare> partShares = ConcessionRefundCalculator.refundShareByWindow(part.amountVnd(), windows, part.effectiveFrom());
            for (int i = 0; i < refundByWindow.length; i++) {
                refundByWindow[i] += partShares.get(i).amountVnd();
            }
        }
        List<MonthShare> net = new java.util.ArrayList<>();
        for (int i = 0; i < priceShares.size(); i++) {
            MonthShare price = priceShares.get(i);
            long refund = refundByWindow[i];
            if (refund > price.amountVnd()) {
                log.warn("[PassAllocationService.allocateDueWindows] Ticket {} window {}..{}: refund share {} is above the window amount {}, cut",
                        ticket.passengerTicketId(), price.windowStart(), price.windowEnd(), refund, price.amountVnd());
            }
            net.add(new MonthShare(price.windowStart(), price.windowEnd(),
                    ConcessionRefundCalculator.netWindowAmountVnd(price.amountVnd(), refund)));
        }
        return net;
    }

    // One (ticket, window) pair: reads rides, computes weights, writes the allocation and its lines.
    private void allocateWindow(UUID passengerTicketId, MonthShare share) {
        List<RouteUsage> usages = rideQuery().ridesOfTicketInWindow(passengerTicketId, share.windowStart(), share.windowEnd());
        List<UsageWeight> usageWeights = usages.stream().map(usage -> {
            FareWeightRateResponse rate = fareService.getFareWeightRate(usage.transportMode(), share.windowEnd());
            long weight = DtiAllocationCalculator.weightMilli(usage.boardingsCount(), usage.totalDistanceM(), rate.getBaseFareVnd(),
                    rate.getPerKmVnd());
            return new UsageWeight(usage, rate, weight);
        }).toList();
        long totalWeight = usageWeights.stream().mapToLong(UsageWeight::weightMilli).sum();

        OffsetDateTime now = OffsetDateTime.now(clock);
        AllocationBucket bucket = totalWeight == 0 ? AllocationBucket.UNALLOCATED_POOL : AllocationBucket.ROUTE_PRORATA;
        PassAllocation allocation = PassAllocation.builder()
                .passAllocationId(UUID.randomUUID())
                .passengerTicketId(passengerTicketId)
                .windowStart(share.windowStart())
                .windowEnd(share.windowEnd())
                .isProvisional(false)
                .pricePaidVnd(share.amountVnd())
                .totalWeightMilli(totalWeight)
                .formulaVersion(FORMULA_VERSION)
                .allocationBucket(bucket)
                .status(PassAllocationStatus.CALCULATED)
                .calculatedAt(now)
                .createdBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .updatedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .build();
        passAllocationRepository.save(allocation);

        if (totalWeight > 0) {
            writeLines(allocation, usageWeights, share.amountVnd());
        }
        log.info("[PassAllocationService.allocateWindow] Ticket {} window {}..{}: bucket {}, {} line(s)", passengerTicketId,
                share.windowStart(), share.windowEnd(), bucket, usages.size());
    }

    private void writeLines(PassAllocation allocation, List<UsageWeight> usageWeights, long priceVnd) {
        List<RouteWeight> routeWeights = usageWeights.stream()
                .map(uw -> new RouteWeight(uw.usage().routeId(), uw.weightMilli())).toList();
        List<RouteShare> shares = DtiAllocationCalculator.splitByWeight(priceVnd, routeWeights);
        Map<Integer, Long> amountByRoute = shares.stream()
                .collect(Collectors.toMap(RouteShare::routeId, RouteShare::amountVnd, Long::sum));

        for (UsageWeight usageWeight : usageWeights) {
            RouteUsage usage = usageWeight.usage();
            FareWeightRateResponse rate = usageWeight.rate();
            PassAllocationLine line = PassAllocationLine.builder()
                    .passAllocationId(allocation.getPassAllocationId())
                    .routeId(usage.routeId())
                    .organizationId(usage.organizationId())
                    .modeId(modeIdOf(usage.transportMode()))
                    .boardingsCount(usage.boardingsCount())
                    .totalDistanceM(usage.totalDistanceM())
                    .baseFareVndUsed(rate.getBaseFareVnd())
                    .perKmVndUsed(rate.getPerKmVnd())
                    .weightMilli(usageWeight.weightMilli())
                    .allocatedAmountVnd(amountByRoute.get(usage.routeId()))
                    .build();
            passAllocationLineRepository.save(line);
        }
    }

    // One route's ride usage with the rate used and the weight computed from it, kept together to avoid recomputing.
    private record UsageWeight(RouteUsage usage, FareWeightRateResponse rate, long weightMilli) {
    }

    // Same mode-code convention as FareServiceImpl.quote: BRT prices and is coded as BUS (no BRT row in tblTransportMode).
    private Short modeIdOf(TransportMode transportMode) {
        String modeCode = transportMode == TransportMode.METRO ? "METRO" : "BUS";
        return fareRuleRepository.findModeId(modeCode)
                .orElseThrow(() -> new IllegalStateException("No tblTransportMode row for " + modeCode));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PassAllocationResponse> findForPeriod(LocalDate periodStart, LocalDate periodEnd, UUID settlementRunId) {
        log.info("[PassAllocationService.findForPeriod] {}..{}, settlementRunId={}", periodStart, periodEnd, settlementRunId);
        List<PassAllocation> allocations = passAllocationRepository.findForPeriod(periodStart, periodEnd,
                PassAllocationStatus.INCLUDED_IN_SETTLEMENT, PassAllocationStatus.VOID, settlementRunId);
        List<UUID> allocationIds = allocations.stream().map(PassAllocation::getPassAllocationId).toList();
        // One query for every line of the period, instead of one per allocation (review F5).
        Map<UUID, List<PassAllocationLineResponse>> linesByAllocation = passAllocationLineRepository.findByPassAllocationIdIn(allocationIds)
                .stream().collect(Collectors.groupingBy(PassAllocationLine::getPassAllocationId,
                        Collectors.mapping(passAllocationMapper::toLineResponse, Collectors.toList())));
        return allocations.stream()
                .map(allocation -> passAllocationMapper.toResponse(allocation,
                        linesByAllocation.getOrDefault(allocation.getPassAllocationId(), List.of())))
                .toList();
    }

    @Override
    @Transactional
    public void markIncludedInSettlement(List<UUID> passAllocationIds, UUID settlementRunId) {
        log.info("[PassAllocationService.markIncludedInSettlement] {} allocation(s), settlementRunId={}", passAllocationIds.size(),
                settlementRunId);
        List<PassAllocation> allocations = passAllocationRepository.findAllById(passAllocationIds);
        List<PassAllocation> toUpdate = new ArrayList<>();
        int skipped = 0;
        for (PassAllocation allocation : allocations) {
            // Already INCLUDED_IN_SETTLEMENT under a different run (possibly approved already): skip it, do not steal
            // it into this run; the rest of the batch still proceeds (review R2).
            boolean includedElsewhere = allocation.getStatus() == PassAllocationStatus.INCLUDED_IN_SETTLEMENT
                    && !settlementRunId.equals(allocation.getSettlementRunId());
            if (includedElsewhere) {
                log.warn("[PassAllocationService.markIncludedInSettlement] Allocation {} is already under run {}, not run {}; skipping",
                        allocation.getPassAllocationId(), allocation.getSettlementRunId(), settlementRunId);
                systemLogService.log("PassAllocationService", "markIncludedInSettlement", "WARN",
                        "Allocation " + allocation.getPassAllocationId() + " already under run " + allocation.getSettlementRunId()
                                + ", requested run " + settlementRunId + " skipped");
                skipped++;
                continue;
            }
            allocation.setStatus(PassAllocationStatus.INCLUDED_IN_SETTLEMENT);
            allocation.setSettlementRunId(settlementRunId);
            allocation.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
            toUpdate.add(allocation);
        }
        passAllocationRepository.saveAll(toUpdate);
        systemLogService.log("PassAllocationService", "markIncludedInSettlement", "INFO",
                toUpdate.size() + " allocation(s) marked for run " + settlementRunId + ", " + skipped + " skipped");
    }

    // The real RideQuery of module Đo when it exists, else the default that refuses (UNI-32 Q2).
    private RideQuery rideQuery() {
        return rideQueryProvider.getIfAvailable(NotConnectedRideQuery::new);
    }
}
