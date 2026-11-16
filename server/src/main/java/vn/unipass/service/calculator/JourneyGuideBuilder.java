package vn.unipass.service.calculator;

import java.util.ArrayList;
import java.util.List;
import vn.unipass.service.calculator.journey.GuideStep;
import vn.unipass.service.calculator.journey.JourneyNetwork;
import vn.unipass.service.calculator.journey.PlannerRoute;
import vn.unipass.service.calculator.journey.RawJourney;
import vn.unipass.service.calculator.journey.RawLeg;

/**
 * Turns a journey into guide steps. Every number comes from the leg it describes; a bus ride is followed by the reminder to
 * tap out. Source: .vibe/UNI-91/SPECS.md §1.12, §1.13; CLAUDE.md (no tap-out means FARE_RELEASE is 0).
 */
public final class JourneyGuideBuilder {

    private JourneyGuideBuilder() {}

    /** One step per leg, with a tap-out reminder after each bus ride (SPECS 1.12). */
    public static List<GuideStep> build(RawJourney journey, JourneyNetwork network) {
        List<GuideStep> steps = new ArrayList<>();
        for (RawLeg leg : journey.legs()) {
            switch (leg.kind()) {
                case WALK_ACCESS -> steps.add(new GuideStep(GuideStep.Code.WALK_TO_STOP, leg.distanceM(), leg.minutes(), 0, "",
                        "", network.stop(leg.toStopId()).stopName()));
                case WALK_TRANSFER -> steps.add(new GuideStep(GuideStep.Code.TRANSFER_WALK, leg.distanceM(), leg.minutes(), 0,
                        "", network.stop(leg.fromStopId()).stopName(), network.stop(leg.toStopId()).stopName()));
                case WALK_EGRESS -> steps.add(new GuideStep(GuideStep.Code.WALK_TO_DESTINATION, leg.distanceM(), leg.minutes(),
                        0, "", network.stop(leg.fromStopId()).stopName(), ""));
                case RIDE -> {
                    PlannerRoute route = network.routeOfVariant(leg.routeVariantId());
                    GuideStep.Code code = route.metro() ? GuideStep.Code.RIDE_METRO : GuideStep.Code.RIDE_BUS;
                    steps.add(new GuideStep(code, leg.distanceM(), leg.minutes(), leg.toSeqNo() - leg.fromSeqNo(),
                            route.routeCode(), network.stop(leg.fromStopId()).stopName(),
                            network.stop(leg.toStopId()).stopName()));
                    if (!route.metro()) {
                        steps.add(new GuideStep(GuideStep.Code.TAP_OUT_REMINDER, 0, 0, 0, route.routeCode(), "",
                                network.stop(leg.toStopId()).stopName()));
                    }
                }
            }
        }
        return steps;
    }
}
