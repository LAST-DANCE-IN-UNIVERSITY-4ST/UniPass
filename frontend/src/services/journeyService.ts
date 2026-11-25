import { apiRequest } from "../lib/api/apiClient"
import type { Journey, JourneyRecommendRequest, JourneyRecommendResponse } from "../features/journey/types"

/**
 * Makes a journey safe to draw when an older server leaves out a field that a newer one sends: the stops of a ride and its
 * direction default to none, and a missing total distance is the sum of the leg distances (metres, as the server counts them). UNI-91 SPECS 1.20.
 */
function withDefaults(journey: Journey): Journey {
  const legs = journey.legs.map((leg) => ({ ...leg, stops: leg.stops ?? [], towards: leg.towards ?? "" }))
  const totalDistanceM =
    typeof journey.totalDistanceM === "number" ? journey.totalDistanceM : legs.reduce((sum, leg) => sum + leg.distanceM, 0)
  return { ...journey, legs, totalDistanceM }
}

/** Asks the server for bus and metro journeys from a start to an end. The server prices them; nothing is computed here. UNI-91. */
export async function recommendJourneys(request: JourneyRecommendRequest): Promise<JourneyRecommendResponse> {
  const response = await apiRequest<JourneyRecommendResponse>("/journeys/recommend", { method: "POST", body: request })
  return { ...response, rankingModel: response.rankingModel ?? "FALLBACK_RULE", rankingModelVersion: response.rankingModelVersion ?? "", journeys: response.journeys.map(withDefaults) }
}
