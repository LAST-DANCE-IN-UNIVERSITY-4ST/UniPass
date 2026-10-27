package vn.unipass.fare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.enums.TransportMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.FareService;

/** UNI-24 TEST.md T1 to T17: fare quote and fare weight rate read from tblFareRule (srs-04 UP-FARE-01..06). */
class FareQuoteScenarioTest extends FareScenarioSupport {

    @Autowired
    private FareService fareService;

    // Posts a quote request; onDate null leaves the field out so the default day is used.
    private ResultActions quote(String mode, String payment, int metres, LocalDate onDate) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("transportMode", mode);
        body.put("paymentClass", payment);
        body.put("distanceMetres", metres);
        if (onDate != null) {
            body.put("onDate", onDate.toString());
        }
        return mvc.perform(postQuote(body));
    }

    @Test
    @DisplayName("UNI-24 T1 metro electronic 700 m is 8,595 VND (UP-FARE-04)")
    void t1_metroSevenHundredMetres() throws Exception {
        quote("METRO", "ELECTRONIC", 700, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(8595))
                .andExpect(jsonPath("$.data.fareRuleCode").value("METRO_ELECTRONIC_2025"));
    }

    @Test
    @DisplayName("UNI-24 T2 metro electronic 12,500 m is 18,625 VND (UP-FARE-04)")
    void t2_metroTwelveAndHalfKm() throws Exception {
        quote("METRO", "ELECTRONIC", 12500, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(18625));
    }

    @Test
    @DisplayName("UNI-24 T3 bus cash 1,000 m is 4,000 VND (UP-FARE-04)")
    void t3_busCashOneKm() throws Exception {
        quote("BUS", "CASH", 1000, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(4000))
                .andExpect(jsonPath("$.data.fareRuleCode").value("BUS_CASH_2025"));
    }

    @Test
    @DisplayName("UNI-24 T4 bus electronic 1,000 m is 3,450 VND, not rounded up (04 §1, srs-04 Q6)")
    void t4_busElectronicIsNotRoundedUp() throws Exception {
        quote("BUS", "ELECTRONIC", 1000, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(3450));
    }

    @Test
    @DisplayName("UNI-24 T5 metro cash 700 m is rounded up from 8,595 to 9,000 VND (UP-FARE-03)")
    void t5_metroCashRoundsUp() throws Exception {
        quote("METRO", "CASH", 700, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(9000))
                .andExpect(jsonPath("$.data.fareRuleCode").value("METRO_CASH_2025"));
    }

    @Test
    @DisplayName("UNI-24 T6 bus electronic 1,234 m cuts 3,555.3 to 3,555 VND (Q5 a)")
    void t6_partBelowOneVndIsCut() throws Exception {
        quote("BUS", "ELECTRONIC", 1234, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(3555));
    }

    @Test
    @DisplayName("UNI-24 T7 distance 0 is the flag fall, 3,000 VND for a bus (04 §1)")
    void t7_zeroDistance() throws Exception {
        quote("BUS", "ELECTRONIC", 0, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(3000));
    }

    @Test
    @DisplayName("UNI-24 T8 the response names the rule, its id and its rates (Q2)")
    void t8_responseCarriesTheRule() throws Exception {
        int expectedId = fareRuleId("METRO_ELECTRONIC_2025");

        quote("METRO", "ELECTRONIC", 700, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareRuleId").value(expectedId))
                .andExpect(jsonPath("$.data.baseFareVnd").value(8000))
                .andExpect(jsonPath("$.data.perKmVnd").value(850))
                .andExpect(jsonPath("$.data.paymentClass").value("ELECTRONIC"))
                .andExpect(jsonPath("$.data.onDate").value("2026-10-27"));
    }

    @Test
    @DisplayName("UNI-24 T9 BRT is priced by the bus rule (08-revenue-clearing.md BRT example, Q8)")
    void t9_brtIsPricedAsBus() throws Exception {
        quote("BRT", "ELECTRONIC", 1000, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(3450))
                .andExpect(jsonPath("$.data.fareRuleCode").value("BUS_ELECTRONIC_2025"));
    }

    @Test
    @DisplayName("UNI-24 T10 without onDate the Vietnam date is used, 28/10 at 00:30 Vietnam time (Q1 a, D5)")
    void t10_defaultDayIsVietnamDay() throws Exception {
        closeRule("BUS_ELECTRONIC_2025", LocalDate.of(2026, 10, 28));
        addRule("FIX_BUS_ELEC_NEW", "BUS", "ELECTRONIC", 3500, 500, "BOARD_TO_ALIGHT", "NONE", 1, "ACTIVE",
                LocalDate.of(2026, 10, 28), null);
        clock.set(Instant.parse("2026-10-27T17:30:00Z"));

        quote("BUS", "ELECTRONIC", 1000, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(4000)) // fixture 3,500 + 500 x 1 km
                .andExpect(jsonPath("$.data.fareRuleCode").value("FIX_BUS_ELEC_NEW"));
    }

    @Test
    @DisplayName("UNI-24 T11 a day before every rule is 404 FARE_RULE_NOT_FOUND and no fare (Q4)")
    void t11_noRuleForTheDay() throws Exception {
        quote("BUS", "ELECTRONIC", 1000, LocalDate.of(2025, 6, 26))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.FARE_RULE_NOT_FOUND.getMessage()))
                .andExpect(jsonPath("$.data.fareVnd").doesNotExist());
    }

    @Test
    @DisplayName("UNI-24 T12a a request without paymentClass is 400 (Q1)")
    void t12a_missingPaymentClass() throws Exception {
        mvc.perform(postQuote("{\"transportMode\":\"BUS\",\"distanceMetres\":1000}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-24 T12b a negative distance is 400 (1.10)")
    void t12b_negativeDistance() throws Exception {
        quote("BUS", "ELECTRONIC", -1, D0)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-24 T12c a distance of 1000.5 is refused with 400, not cut to 1000 (1.10, D6)")
    void t12c_fractionalDistance() throws Exception {
        mvc.perform(postQuote("{\"transportMode\":\"BUS\",\"paymentClass\":\"ELECTRONIC\",\"distanceMetres\":1000.5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-24 T12d a request without transportMode is 400 (Q1)")
    void t12d_missingTransportMode() throws Exception {
        mvc.perform(postQuote("{\"paymentClass\":\"ELECTRONIC\",\"distanceMetres\":1000}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("UNI-24 T13 after a price change the old day keeps the old price and the new day the new (UP-FARE-06)")
    void t13_priceChangeKeepsOldDays() throws Exception {
        closeRule("BUS_ELECTRONIC_2025", LocalDate.of(2026, 11, 1));
        addRule("FIX_BUS_ELEC_NEW", "BUS", "ELECTRONIC", 3500, 500, "BOARD_TO_ALIGHT", "NONE", 1, "ACTIVE",
                LocalDate.of(2026, 11, 1), null);

        quote("BUS", "ELECTRONIC", 1000, LocalDate.of(2026, 10, 31))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(3450))
                .andExpect(jsonPath("$.data.fareRuleCode").value("BUS_ELECTRONIC_2025"));
        quote("BUS", "ELECTRONIC", 1000, LocalDate.of(2026, 11, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(4000)) // fixture 3,500 + 500 x 1 km
                .andExpect(jsonPath("$.data.fareRuleCode").value("FIX_BUS_ELEC_NEW"));
    }

    @Test
    @DisplayName("UNI-24 T14a a closed rule still prices a stored ride at its old price (UP-FARE-06, Q7 ii)")
    void t14a_closedRuleReQuotes() {
        int oldRuleId = fareRuleId("BUS_ELECTRONIC_2025");
        closeRule("BUS_ELECTRONIC_2025", LocalDate.of(2026, 11, 1));
        addRule("FIX_BUS_ELEC_NEW", "BUS", "ELECTRONIC", 3500, 500, "BOARD_TO_ALIGHT", "NONE", 1, "ACTIVE",
                LocalDate.of(2026, 11, 1), null);

        FareQuoteResponse response = fareService.quoteByFareRuleId(oldRuleId, 1000);

        assertThat(response.getFareVnd()).isEqualTo(3450);
        assertThat(response.getFareRuleCode()).isEqualTo("BUS_ELECTRONIC_2025");
        assertThat(response.getTransportMode()).isEqualTo(TransportMode.BUS);
    }

    @Test
    @DisplayName("UNI-24 T14b a DRAFT rule cannot price a ride: FARE_RULE_NOT_FOUND (D2)")
    void t14b_draftRuleIsRefused() {
        addRule("FIX_BUS_DRAFT", "BUS", "ELECTRONIC", 9000, 900, "BOARD_TO_ALIGHT", "NONE", 1, "DRAFT",
                LocalDate.of(2026, 11, 1), null);
        int draftId = fareRuleId("FIX_BUS_DRAFT");

        assertThatThrownBy(() -> fareService.quoteByFareRuleId(draftId, 1000))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FARE_RULE_NOT_FOUND);
    }

    @Test
    @DisplayName("UNI-24 T15 a RETIRED rule is not chosen by the day lookup (1.2)")
    void t15_retiredRuleIsIgnored() throws Exception {
        addRule("FIX_BUS_RETIRED", "BUS", "ELECTRONIC", 9000, 900, "BOARD_TO_ALIGHT", "NONE", 1, "RETIRED",
                LocalDate.of(2025, 6, 27), null);

        quote("BUS", "ELECTRONIC", 1000, D0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fareVnd").value(3450))
                .andExpect(jsonPath("$.data.fareRuleCode").value("BUS_ELECTRONIC_2025"));
    }

    @Test
    @DisplayName("UNI-24 T16a fare weight rate of BUS is 3,000 and 450 per km (UP-FARE-02, 08 §1)")
    void t16a_busWeightRate() {
        FareWeightRateResponse rate = fareService.getFareWeightRate(TransportMode.BUS, D0);

        assertThat(rate.getBaseFareVnd()).isEqualTo(3000);
        assertThat(rate.getPerKmVnd()).isEqualTo(450);
    }

    @Test
    @DisplayName("UNI-24 T16b fare weight rate of METRO is 8,000 and 850 per km (UP-FARE-02, 08 §1)")
    void t16b_metroWeightRate() {
        FareWeightRateResponse rate = fareService.getFareWeightRate(TransportMode.METRO, D0);

        assertThat(rate.getBaseFareVnd()).isEqualTo(8000);
        assertThat(rate.getPerKmVnd()).isEqualTo(850);
    }

    @Test
    @DisplayName("UNI-24 T16c fare weight rate of BRT equals the bus rate (Q8)")
    void t16c_brtWeightRate() {
        FareWeightRateResponse rate = fareService.getFareWeightRate(TransportMode.BRT, D0);

        assertThat(rate.getTransportMode()).isEqualTo(TransportMode.BRT);
        assertThat(rate.getBaseFareVnd()).isEqualTo(3000);
        assertThat(rate.getPerKmVnd()).isEqualTo(450);
    }

    @Test
    @DisplayName("UNI-24 T17a electronic and cash rules that price differently are FARE_RULE_CONFLICT (Q6 c)")
    void t17a_conflictingRules() {
        admin().update("update tblFareRule set PerKmVnd = 500 where FareRuleCode = 'BUS_CASH_2025'");

        assertThatThrownBy(() -> fareService.getFareWeightRate(TransportMode.BUS, D0))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FARE_RULE_CONFLICT);
    }

    @Test
    @DisplayName("UNI-24 T17b a mode with no cash rule on the day is FARE_RULE_NOT_FOUND (D3)")
    void t17b_missingCashRule() {
        closeRule("BUS_CASH_2025", LocalDate.of(2026, 10, 1));

        assertThatThrownBy(() -> fareService.getFareWeightRate(TransportMode.BUS, D0))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FARE_RULE_NOT_FOUND);
    }
}
