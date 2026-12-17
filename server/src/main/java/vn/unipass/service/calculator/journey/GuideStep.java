package vn.unipass.service.calculator.journey;

/**
 * One step of the turn-by-turn guide. The frontend writes the sentence from the code and these numbers; unused numbers are 0
 * and unused names are empty. Source: .vibe/UNI-91/SPECS.md §1.12, docs/specs/architecture/05 §3 step 6.
 */
public record GuideStep(Code code, int distanceM, int minutes, int stopCount, String routeCode, String fromName,
                        String toName) {

    /** Kind of step. */
    public enum Code { WALK_TO_STOP, RIDE_BUS, RIDE_METRO, TAP_OUT_REMINDER, TRANSFER_WALK, WALK_TO_DESTINATION }
}
