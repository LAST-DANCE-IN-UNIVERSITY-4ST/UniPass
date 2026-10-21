package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.unipass.constant.FareConstants;
import vn.unipass.dto.request.fare.FareQuoteRequest;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.enums.TransportMode;
import vn.unipass.service.FareService;
import vn.unipass.service.SystemLogService;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class FareServiceImpl implements FareService {

    SystemLogService systemLogService;

    @Override
    public FareQuoteResponse calculateFare(FareQuoteRequest request) {
        log.info("[FareService.calculateFare] Calculating fare for mode: {}, distance: {}m",
                request.getTransportMode(), request.getDistanceMetres());

        long fareVnd;
        String formula;
        int metres = request.getDistanceMetres();

        if (request.getTransportMode() == TransportMode.METRO) {
            // Metro formula: 8,000 + 850 * (metres / 1000)
            fareVnd = FareConstants.METRO_FLAG_FALL_VND + (FareConstants.METRO_PER_KM_VND * metres / 1000L);
            formula = "8,000 + 850đ/km";
        } else {
            // Bus formula: 3,000 + 450 * (metres / 1000)
            fareVnd = FareConstants.BUS_FLAG_FALL_VND + (FareConstants.BUS_PER_KM_VND * metres / 1000L);
            formula = "3,000 + 450đ/km";
        }

        log.info("[FareService.calculateFare] Calculated fare: {} VND via formula: {}", fareVnd, formula);
        systemLogService.log("FareService", "calculateFare", "INFO",
                "Mode=" + request.getTransportMode() + ", distance=" + metres + "m, fare=" + fareVnd + " VND");

        return FareQuoteResponse.builder()
                .transportMode(request.getTransportMode())
                .distanceMetres(metres)
                .fareVnd(fareVnd)
                .formulaDescription(formula)
                .build();
    }
}
