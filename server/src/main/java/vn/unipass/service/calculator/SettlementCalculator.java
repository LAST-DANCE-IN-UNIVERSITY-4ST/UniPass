package vn.unipass.service.calculator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vn.unipass.domain.clearing.PassAllocationRouteLine;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.domain.clearing.SettlementCalculation;
import vn.unipass.domain.clearing.SettlementCalculation.LineDraft;
import vn.unipass.domain.clearing.SettlementCalculation.StatementFigures;
import vn.unipass.domain.clearing.SettlementParty;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.enums.RevenueClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The money of one settlement run, as pure long maths: it copies the amounts module Thu and module Đo wrote into CR lines
 * and adds them up per organization. It never splits, rounds or recomputes a fare or a DTi share. Subsidy, cash and
 * deduction are 0 in P0. Source: srs-08 UP-CLR-02, 11, 12, 18, 21, 25; docs/database/08-revenue-clearing.md §4.9, §4.10;
 * UNI-66 Q1, Q4, Q8, Q9.
 */
public final class SettlementCalculator {

    // Nothing of these three is built in P0 (UP-CLR-18; Q11; 08 §4.2 on paper).
    private static final long NO_SUBSIDY = 0L;
    private static final long NO_CASH = 0L;
    private static final long NO_DEDUCTION = 0L;

    private SettlementCalculator() {}

    /** Turns the windows and single-ride fares a run takes into lines, one statement per party, and run totals. Source: Q8 (a)–(d). */
    public static SettlementCalculation calculate(List<PassAllocationWindow> windows, List<SingleRideFare> fares,
            List<SettlementParty> parties) {
        Map<Integer, SettlementParty> partyById = new LinkedHashMap<>();
        parties.forEach(party -> partyById.put(party.organizationId(), party));
        List<LineDraft> lines = new ArrayList<>();
        Set<UUID> acceptedAllocationIds = new LinkedHashSet<>();
        Set<Long> rideIds = new LinkedHashSet<>();

        for (PassAllocationWindow window : windows) {
            acceptedAllocationIds.add(window.passAllocationId());
            switch (window.bucket()) {
                case ROUTE_PRORATA -> window.lines().forEach(line -> addPassLine(lines, partyById, window, line));
                case UNALLOCATED_POOL -> { } // Taken by the run without a line (UP-CLR-11, Q1 (b)).
                case DIRECT_SCOPE_ROUTE -> throw new AppException(ErrorCode.SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED);
            }
        }
        for (SingleRideFare fare : fares) {
            rideIds.addAll(fare.rideIds());
            addSingleRideLine(lines, partyById, fare);
        }

        List<StatementFigures> statements = parties.stream().map(party -> statementOf(party, lines)).toList();
        long totalGross = statements.stream().mapToLong(StatementFigures::grossRevenueVnd).reduce(0L, Math::addExact);
        long totalNet = statements.stream().mapToLong(StatementFigures::netPayableVnd).reduce(0L, Math::addExact);
        return new SettlementCalculation(lines, statements, totalGross, NO_SUBSIDY, NO_CASH, NO_DEDUCTION, totalNet,
                acceptedAllocationIds, rideIds);
    }

    /**
     * SHA-256 of the ids the run took: one line per id, "A:" and the lower-case allocation UUID sorted as text, then "R:" and
     * the ride id sorted as a number, joined by a line feed, UTF-8, lower-case hex. Empty input hashes the empty string.
     * Source: srs-08 UP-CLR-21, Q82; UNI-66 Q4.
     */
    public static String inputDataHash(Collection<UUID> passAllocationIds, Collection<Long> rideIds) {
        String text = Stream.concat(
                        passAllocationIds.stream().map(id -> id.toString().toLowerCase()).distinct().sorted().map(id -> "A:" + id),
                        rideIds.stream().distinct().sorted().map(id -> "R:" + id))
                .collect(Collectors.joining("\n"));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", exception);
        }
    }

    // A PASS_PRORATA line keeps the allocated amount as module Thu wrote it; a zero share writes no line (Q8 (a)). The party
    // check comes first, so even a zero row of a non-party is refused (Q9 (A); REVIEW F1). Any other amount is copied as is:
    // V11 CK_tblSettlementLine_Amount refuses one below 0 and the run rolls back.
    private static void addPassLine(List<LineDraft> lines, Map<Integer, SettlementParty> partyById, PassAllocationWindow window,
            PassAllocationRouteLine line) {
        requireParty(partyById, line.organizationId());
        if (line.allocatedAmountVnd() == 0) {
            return;
        }
        lines.add(new LineDraft(line.organizationId(), line.routeId(), RevenueClass.PASS_PRORATA, line.allocatedAmountVnd(),
                window.passAllocationId(), null));
    }

    // One SINGLE_RIDE line per organization, route and business date, as module Đo summed it; a zero fare writes no line (Q8 (b)).
    // The party check comes first, as for a pass line (Q9 (A); REVIEW F1).
    private static void addSingleRideLine(List<LineDraft> lines, Map<Integer, SettlementParty> partyById, SingleRideFare fare) {
        requireParty(partyById, fare.organizationId());
        if (fare.fareAmountVnd() == 0) {
            return;
        }
        lines.add(new LineDraft(fare.organizationId(), fare.routeId(), RevenueClass.SINGLE_RIDE, fare.fareAmountVnd(),
                null, fare.businessDate()));
    }

    // Gross is every CR line of the party; Net = Gross + Subsidy − Cash − Deduction (08 §4.10, Q8 (c)).
    private static StatementFigures statementOf(SettlementParty party, List<LineDraft> lines) {
        long gross = lines.stream().filter(line -> line.organizationId() == party.organizationId())
                .mapToLong(LineDraft::amountVnd).reduce(0L, Math::addExact);
        long net = Math.subtractExact(Math.subtractExact(Math.addExact(gross, NO_SUBSIDY), NO_CASH), NO_DEDUCTION);
        return new StatementFigures(party, gross, NO_SUBSIDY, NO_CASH, NO_DEDUCTION, net);
    }

    // Money of an organization without a statement would sit outside every statement (Q9 (A)).
    private static void requireParty(Map<Integer, SettlementParty> partyById, int organizationId) {
        if (!partyById.containsKey(organizationId)) {
            throw new AppException(ErrorCode.SETTLEMENT_PARTY_MISSING);
        }
    }
}
