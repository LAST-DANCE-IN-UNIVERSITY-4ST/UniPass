package vn.unipass.service.calculator.journey;

import java.util.List;

/** A journey found by the planner, before fares: legs and the time and transfer totals (SPECS 1.5). */
public record RawJourney(List<RawLeg> legs, int transfers, int totalMinutes, int inVehicleMinutes, int waitMinutes,
                         int walkMinutes, int walkMetres) {
}
