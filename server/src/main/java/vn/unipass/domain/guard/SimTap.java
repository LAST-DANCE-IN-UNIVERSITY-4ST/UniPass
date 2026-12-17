package vn.unipass.domain.guard;

/** One ALLOW tap of a simulated card: seconds after the start, device slot, which kind of stop (LEG_FROM, LEG_TO, FAR_FROM, FAR_TO) and IN or OUT. */
public record SimTap(long offsetSeconds, int deviceSlot, String stopKind, int stopIndex, String tapType) {
}
