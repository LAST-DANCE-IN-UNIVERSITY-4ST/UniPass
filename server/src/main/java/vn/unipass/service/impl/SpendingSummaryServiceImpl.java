package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse.Bucket;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse.RouteLine;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse.Totals;
import vn.unipass.enums.TransportMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.SpendingSummaryJdbcRepository;
import vn.unipass.repository.SpendingSummaryJdbcRepository.RideBucket;
import vn.unipass.repository.SpendingSummaryJdbcRepository.RouteRow;
import vn.unipass.repository.SpendingSummaryJdbcRepository.TicketBucket;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SpendingSummaryService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.SpendingPeriodCalculator;

/** See {@link SpendingSummaryService}. Rules: docs in .vibe/UNI-89 PLAN §2 (Q12 b, Q14, Q15 a, Q16). */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class SpendingSummaryServiceImpl implements SpendingSummaryService {

    TransitAccountRepository transitAccountRepository;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    SpendingSummaryJdbcRepository spendingRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public SpendingSummaryResponse summarize(UUID transitAccountId, LocalDate from, LocalDate to, TransportMode mode,
            Integer routeId) {
        log.info("[SpendingSummaryService.summarize] account={}, from={}, to={}, mode={}, routeId={}",
                transitAccountId, from, to, mode, routeId);
        if (!SpendingPeriodCalculator.isValid(from, to)) {
            log.warn("[SpendingSummaryService.summarize] invalid period {}..{}", from, to);
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        requireOwnedAccount(currentUserService.currentUserId(), transitAccountId);

        boolean filtered = mode != null || routeId != null;
        Boolean metroOnly = mode == null ? null : mode == TransportMode.METRO;
        boolean byMonth = "MONTH".equals(SpendingPeriodCalculator.granularity(from, to));
        LocalDate[] before = SpendingPeriodCalculator.previousWindow(from, to);

        Window current = window(transitAccountId, from, to, byMonth, metroOnly, routeId, filtered);
        Window previous = window(transitAccountId, before[0], before[1], byMonth, metroOnly, routeId, filtered);

        List<RouteLine> routes = spendingRepository.routeRows(transitAccountId, from, to, metroOnly, routeId).stream()
                .map(this::toRouteLine)
                .toList();

        systemLogService.log("SpendingSummaryService", "summarize", "INFO",
                "Spending summary " + from + ".." + to + " for account: " + transitAccountId);
        return SpendingSummaryResponse.builder()
                .from(from)
                .to(to)
                .granularity(byMonth ? "MONTH" : "DAY")
                .ticketExcludedByFilter(filtered)
                .totals(current.totals())
                .previousFrom(before[0])
                .previousTo(before[1])
                .previous(previous.totals())
                .series(current.series())
                .byRoute(routes)
                .build();
    }

    // Totals and chart buckets of one period. With a mode or route filter, tickets and refunds are left out (Q14).
    private Window window(UUID account, LocalDate from, LocalDate to, boolean byMonth, Boolean metroOnly,
            Integer routeId, boolean filtered) {
        TreeMap<LocalDate, long[]> buckets = new TreeMap<>(); // [bus, metro, ticket]
        long bus = 0;
        long metro = 0;
        long rides = 0;
        long distance = 0;
        for (RideBucket row : spendingRepository.rideBuckets(account, from, to, byMonth, metroOnly, routeId)) {
            long[] cell = buckets.computeIfAbsent(row.bucket(), k -> new long[3]);
            if (row.metro()) {
                cell[1] += row.amountVnd();
                metro += row.amountVnd();
            } else {
                cell[0] += row.amountVnd();
                bus += row.amountVnd();
            }
            rides += row.rides();
            distance += row.distanceM();
        }
        long ticket = 0;
        long refund = 0;
        if (!filtered) {
            for (TicketBucket row : spendingRepository.ticketBuckets(account, from, to, byMonth)) {
                buckets.computeIfAbsent(row.bucket(), k -> new long[3])[2] += row.amountVnd();
                ticket += row.amountVnd();
            }
            refund = spendingRepository.refundTotal(account, from, to);
        }
        List<Bucket> series = new ArrayList<>();
        for (Map.Entry<LocalDate, long[]> entry : buckets.entrySet()) {
            long[] cell = entry.getValue();
            series.add(Bucket.builder().bucketStart(entry.getKey()).busVnd(cell[0]).metroVnd(cell[1])
                    .ticketVnd(cell[2]).build());
        }
        Totals totals = Totals.builder().totalVnd(bus + metro + ticket).busVnd(bus).metroVnd(metro).ticketVnd(ticket)
                .refundVnd(refund).rideCount(rides).distanceM(distance).build();
        return new Window(totals, series);
    }

    private RouteLine toRouteLine(RouteRow row) {
        return RouteLine.builder().routeId(row.routeId()).routeCode(row.routeCode()).routeName(row.routeName())
                .mode(row.metro() ? "METRO" : "BUS").rideCount(row.rides()).amountVnd(row.amountVnd()).build();
    }

    // 404 when the account does not exist, then 403 when the caller is not its owner (same order as the wallet).
    private void requireOwnedAccount(UUID userId, UUID transitAccountId) {
        if (transitAccountRepository.findById(transitAccountId).isEmpty()) {
            log.warn("[SpendingSummaryService.summarize] No transit account {}", transitAccountId);
            throw new AppException(ErrorCode.WALLET_NOT_FOUND);
        }
        if (!accountOwnership.isOwner(userId, transitAccountId)) {
            log.warn("[SpendingSummaryService.summarize] User {} does not own account {}", userId, transitAccountId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private record Window(Totals totals, List<Bucket> series) {
    }
}
