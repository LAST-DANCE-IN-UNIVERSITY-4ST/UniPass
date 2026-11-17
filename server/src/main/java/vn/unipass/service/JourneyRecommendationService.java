package vn.unipass.service;

import vn.unipass.dto.request.journey.JourneyRecommendRequest;
import vn.unipass.dto.response.journey.JourneyRecommendResponse;

/** Suggests bus and metro journeys from a start to an end. Source: .vibe/UNI-91/SPECS.md §1. */
public interface JourneyRecommendationService {

    /**
     * Finds the stops near each end, plans journeys, prices every ride leg with the fare service, drops journeys another one
     * beats on time, fare and transfers, ranks the rest for the passenger and writes the guide. Reads only: no ledger row,
     * no ticket or wallet change (SPECS 1.11). A start equal to the end fails with 400; no journey is an empty list.
     */
    JourneyRecommendResponse recommend(JourneyRecommendRequest request);
}
