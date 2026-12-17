package vn.unipass.dto.response.guard;

/** Result of the simulation of one transport mode: how many simulated cards were created for it. Source: SPECS Q12, Q36 (a), Q57. */
public record SimulationResponse(String mode, int normalCards, int fraudCards, long seed, boolean alreadyExisted) {
}
