package vn.unipass.service;

import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.response.fare.FareQuoteResponse;

public interface FareService {

    FareQuoteResponse calculateFare(FareQuoteRequest request);
}
