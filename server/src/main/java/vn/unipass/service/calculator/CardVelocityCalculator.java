package vn.unipass.service.calculator;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import vn.unipass.domain.guard.CardVelocityHit;

/**
 * Card rule for refused taps that carry no route (RouteId IS NULL), which no model counts (SPECS Q56, Q60, Q67). A sliding window: a group
 * of refused taps breaks the rule when the time from its first to its last tap is at most the window, boundary included (Q73).
 */
public final class CardVelocityCalculator {

    private CardVelocityCalculator() {
    }

    /** The first run of refused taps that reaches the short rule (failShort in shortMinutes) or the long rule (failLong in longMinutes); empty when none. Source: SPECS Q60, Q73. */
    public static Optional<CardVelocityHit> firstBreach(List<OffsetDateTime> refusedAt, int failShort, int shortMinutes, int failLong, int longMinutes) {
        List<OffsetDateTime> sorted = refusedAt.stream().sorted().toList();
        Optional<CardVelocityHit> shortHit = firstRun(sorted, failShort, shortMinutes);
        Optional<CardVelocityHit> longHit = firstRun(sorted, failLong, longMinutes);
        if (shortHit.isPresent() && longHit.isPresent()) {
            return shortHit.get().firstAt().isAfter(longHit.get().firstAt()) ? longHit : shortHit;
        }
        return shortHit.isPresent() ? shortHit : longHit;
    }

    // Window starts at each refused tap in turn; it breaks the rule with at least `needed` taps up to `minutes` later (inclusive).
    private static Optional<CardVelocityHit> firstRun(List<OffsetDateTime> sorted, int needed, int minutes) {
        for (int i = 0; i + needed <= sorted.size(); i++) {
            OffsetDateTime limit = sorted.get(i).plus(Duration.ofMinutes(minutes));
            int count = 0;
            OffsetDateTime last = sorted.get(i);
            for (int j = i; j < sorted.size() && !sorted.get(j).isAfter(limit); j++) {
                count++;
                last = sorted.get(j);
            }
            if (count >= needed) {
                return Optional.of(new CardVelocityHit(count, minutes, sorted.get(i), last));
            }
        }
        return Optional.empty();
    }
}
