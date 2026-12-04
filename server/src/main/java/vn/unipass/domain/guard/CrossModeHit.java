package vn.unipass.domain.guard;

/** Two consecutive taps of one card on different transport modes that need a speed above the ceiling (SPECS Q55); {@code second} is the later tap. */
public record CrossModeHit(GuardTapPoint first, GuardTapPoint second, double speedKmh, int ceilingKmh) {
}
