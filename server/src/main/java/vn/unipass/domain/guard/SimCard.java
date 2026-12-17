package vn.unipass.domain.guard;

import java.util.List;

/** One simulated card with its label (fraud true or false), the scenario that made it and its taps, refused taps and rides. */
public record SimCard(int index, boolean fraud, String scenario, List<SimTap> taps, List<SimAttempt> attempts, List<SimRide> rides) {
}
