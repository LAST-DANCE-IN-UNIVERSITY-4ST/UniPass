package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.guard.SimulationResponse;

/**
 * Creates the simulated cards of the AI Guard demo (SPECS Q12, Q36 a): cards, taps, refused taps, rides and one SIMULATED label per card, all in
 * the database so the one feature builder reads them like real data. A card is simulated if it has a SIMULATED label. It writes no money row.
 */
public interface GuardSimulationService {

    /**
     * Creates the configured number of normal and fraud cards for each transport mode (seed from .env), on that mode's own stops; a mode whose
     * cards already exist is left alone and says so (SPECS Q57, Q62). One response per mode.
     */
    List<SimulationResponse> generate();
}
