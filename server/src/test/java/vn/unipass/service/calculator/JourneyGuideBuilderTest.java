package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.journey.GuideStep;
import vn.unipass.service.calculator.journey.JourneyNetwork;
import vn.unipass.service.calculator.journey.PlannerRoute;
import vn.unipass.service.calculator.journey.PlannerRouteStop;
import vn.unipass.service.calculator.journey.PlannerStop;
import vn.unipass.service.calculator.journey.RawJourney;
import vn.unipass.service.calculator.journey.RawLeg;

/** UNI-91 TEST.md U21: the guide steps carry the numbers of their legs, and a bus ride is followed by the tap-out reminder (SPECS 1.12, 1.13). */
class JourneyGuideBuilderTest {

    private static final JourneyNetwork NETWORK = JourneyNetwork.of(
            List.of(new PlannerStop(1, "S1", "Hà Đông", 21.0000, 105.8000), new PlannerStop(2, "S2", "Nguyễn Trãi", 21.0100, 105.8000),
                    new PlannerStop(3, "S3", "Ga X", 21.0110, 105.8000), new PlannerStop(4, "S4", "Ga Y", 21.0300, 105.8000)),
            List.of(new PlannerRoute(10, 1, "04", "Bus 04", false, List.of(new PlannerRouteStop(1, 1, 0), new PlannerRouteStop(2, 7, 3300))),
                    new PlannerRoute(20, 2, "METRO_2A", "Metro 2A", true, List.of(new PlannerRouteStop(3, 2, 0), new PlannerRouteStop(4, 5, 700)))),
            200, 80);

    private static final RawJourney JOURNEY = new RawJourney(List.of(
            new RawLeg(RawLeg.Kind.WALK_ACCESS, RawLeg.POINT, 1, 0, 0, 0, 220, 3, 0),
            new RawLeg(RawLeg.Kind.RIDE, 1, 2, 10, 1, 7, 3300, 11, 5),
            new RawLeg(RawLeg.Kind.WALK_TRANSFER, 2, 3, 0, 0, 0, 250, 3, 0),
            new RawLeg(RawLeg.Kind.RIDE, 3, 4, 20, 2, 5, 700, 1, 3),
            new RawLeg(RawLeg.Kind.WALK_EGRESS, 4, RawLeg.POINT, 0, 0, 0, 300, 4, 0)), 1, 27, 12, 8, 10, 770);

    @Test
    @DisplayName("U21: walk 220 m 3 min, bus 04 six stops + tap-out reminder, walk 250 m 3 min, metro three stops, walk 300 m 4 min, each with its own numbers and names")
    void stepsCarryTheNumbersOfTheirLegs() {
        List<GuideStep> steps = JourneyGuideBuilder.build(JOURNEY, NETWORK);
        assertThat(steps).containsExactly(
                new GuideStep(GuideStep.Code.WALK_TO_STOP, 220, 3, 0, "", "", "Hà Đông"),
                new GuideStep(GuideStep.Code.RIDE_BUS, 3300, 11, 6, "04", "Hà Đông", "Nguyễn Trãi"),
                new GuideStep(GuideStep.Code.TAP_OUT_REMINDER, 0, 0, 0, "04", "", "Nguyễn Trãi"),
                new GuideStep(GuideStep.Code.TRANSFER_WALK, 250, 3, 0, "", "Nguyễn Trãi", "Ga X"),
                new GuideStep(GuideStep.Code.RIDE_METRO, 700, 1, 3, "METRO_2A", "Ga X", "Ga Y"),
                new GuideStep(GuideStep.Code.WALK_TO_DESTINATION, 300, 4, 0, "", "Ga Y", ""));
    }
}
