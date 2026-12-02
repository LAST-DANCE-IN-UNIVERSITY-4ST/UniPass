package vn.unipass.service;

import vn.unipass.dto.response.guard.SimulationResponse;

/**
 * Creates the simulated cards of the AI Guard demo (SPECS Q12, Q36 a): cards, taps, refused taps, rides and one SIMULATED label per card, all in
 * the database so the one feature builder reads them like real data. A card is simulated if it has a SIMULATED label. It writes no money row.
 */
public interface GuardSimulationService {

    /** Creates the configured number of normal and fraud cards (seed from .env); does nothing and says so if they already exist. */
    SimulationResponse generate();
}
