package vn.unipass.service.calculator.journey;

/** A stop the planner knows: id, code, name and coordinates. Source: docs/database/02-organization-network.md tblStop. */
public record PlannerStop(int stopId, String stopCode, String stopName, double latitude, double longitude) {
}
