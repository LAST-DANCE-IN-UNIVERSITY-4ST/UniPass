package vn.unipass.service.calculator.journey;

/**
 * One leg of a journey before pricing. The from or to stop id is {@link #POINT} when the leg starts or ends at the
 * passenger's own point (access and egress walks). A ride carries the route variant, stop sequence numbers, metres and the
 * wait at the boarding stop.
 */
public record RawLeg(Kind kind, int fromStopId, int toStopId, int routeVariantId, int fromSeqNo, int toSeqNo, int distanceM,
                     int minutes, int waitMinutes) {

    /** Marks the passenger's own point in a walking leg. */
    public static final int POINT = 0;

    /** What the leg is. */
    public enum Kind { WALK_ACCESS, WALK_TRANSFER, WALK_EGRESS, RIDE }
}
