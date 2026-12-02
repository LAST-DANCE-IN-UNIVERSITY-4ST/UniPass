package vn.unipass.dto.response.guard;

/** Result of the simulation: how many simulated cards were created. Source: SPECS Q12, Q36 (a). */
public record SimulationResponse(int normalCards, int fraudCards, long seed, boolean alreadyExisted) {
}
