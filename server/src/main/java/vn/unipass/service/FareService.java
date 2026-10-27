package vn.unipass.service;

import java.time.LocalDate;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.enums.TransportMode;

public interface FareService {

    /** Quotes a single-ride fare from the rule in force on the day (FareQuote, 03-giao-dien-module.md). */
    FareQuoteResponse calculateFare(FareQuoteRequest request);

    /** Re-quotes a distance under one stored rule, even one closed since, so an old ride keeps its price (UP-FARE-06). */
    FareQuoteResponse quoteByFareRuleId(Integer fareRuleId, Integer distanceMetres);

    /** Flag fall and price per km of a mode on a day, for the DTi weight (FareWeightRate, 03-giao-dien-module.md). */
    FareWeightRateResponse getFareWeightRate(TransportMode transportMode, LocalDate onDate);
}
