package vn.unipass.service.calculator;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/**
 * Keeps the journeys that no other journey beats on all three counts (minutes, fare, transfers). Equal triples keep one.
 * Source: .vibe/UNI-91/SPECS.md §1.14; docs/specs/architecture/04 §5.1.
 */
public final class JourneyParetoFilter {

    private JourneyParetoFilter() {}

    /** The non-dominated journeys in their original order; a repeated triple keeps only the first (SPECS 1.14). */
    public static <T> List<T> filter(List<T> items, ToIntFunction<T> minutes, ToLongFunction<T> fareVnd,
                                     ToIntFunction<T> transfers) {
        List<T> kept = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            T candidate = items.get(i);
            boolean dominated = false;
            for (int j = 0; j < items.size() && !dominated; j++) {
                if (i == j) {
                    continue;
                }
                T other = items.get(j);
                boolean notWorse = minutes.applyAsInt(other) <= minutes.applyAsInt(candidate)
                        && fareVnd.applyAsLong(other) <= fareVnd.applyAsLong(candidate)
                        && transfers.applyAsInt(other) <= transfers.applyAsInt(candidate);
                boolean better = minutes.applyAsInt(other) < minutes.applyAsInt(candidate)
                        || fareVnd.applyAsLong(other) < fareVnd.applyAsLong(candidate)
                        || transfers.applyAsInt(other) < transfers.applyAsInt(candidate);
                boolean sameTriple = notWorse && !better;
                dominated = (notWorse && better) || (sameTriple && j < i);
            }
            if (!dominated) {
                kept.add(candidate);
            }
        }
        return kept;
    }
}
