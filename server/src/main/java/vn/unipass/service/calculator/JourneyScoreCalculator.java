package vn.unipass.service.calculator;

/**
 * Ranking score of a journey as integer micro-minutes: lower is better. Time terms use the weights per minute; the fare term
 * is fare times the cost weight, scaled by the priority percent and, for a low wallet, the low-wallet percent. The score
 * never writes an amount. Source: .vibe/UNI-91/SPECS.md §1.14, §1.15, Q13.
 */
public final class JourneyScoreCalculator {

    private JourneyScoreCalculator() {}

    /** Weights from configuration: micro-minutes per minute, per transfer, and per VND of fare (SPECS Q13). */
    public record Weights(long inVehicle, long waiting, long walk, long transfer, long costPerVnd, int lowWalletCostPct) {
    }

    /** Disutility of one journey in micro-minutes (SPECS Q13); the fare is what the rider pays, 0 for a pass or Ring 1. */
    public static long disutility(int inVehicleMinutes, int waitMinutes, int walkMinutes, int transfers, long payableFareVnd,
                                  int priorityPct, boolean lowWallet, Weights weights) {
        long time = inVehicleMinutes * weights.inVehicle()
                + waitMinutes * weights.waiting()
                + walkMinutes * weights.walk()
                + transfers * weights.transfer();
        int walletPct = lowWallet ? weights.lowWalletCostPct() : 100;
        long cost = payableFareVnd * weights.costPerVnd() * priorityPct * walletPct / 10_000L;
        return time + cost;
    }
}
