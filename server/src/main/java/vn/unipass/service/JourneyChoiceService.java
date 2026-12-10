package vn.unipass.service;

import vn.unipass.dto.request.journey.ChooseJourneyRequest;

/** Writes a journey search into the real dataset when a logged-in passenger opens one of its journeys. Never touches money. */
public interface JourneyChoiceService {

    /**
     * Checks the signed result and writes every journey shown, with the opened one marked chosen, into the dataset "Dữ liệu thật".
     * A second click on the same search replaces the first, so the last click is the label. A guest, an unsigned or changed result, a
     * result of another search or a journey number that was not shown is refused. Source: .vibe/UNI-91 SPECS 1.49 to 1.52, Q70.
     */
    void recordChoice(String queryId, ChooseJourneyRequest request);
}
