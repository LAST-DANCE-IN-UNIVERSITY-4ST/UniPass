package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.entity.FareRule;
import vn.unipass.enums.FareRoundingMode;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.TransportMode;

/** UNI-62 TEST.md U7, U8: FareMapper takes transportMode and onDate from the request, never recomputes money. */
class FareMapperTest {

    private final FareMapper mapper = Mappers.getMapper(FareMapper.class);

    @Test
    @DisplayName("UNI-62 U7 transportMode and onDate come from the request, not the rule; BRT is priced as the BUS rule")
    void u7_transportModeAndOnDateFromRequest() {
        FareRule rule = FareRule.builder()
                .fareRuleId(1)
                .fareRuleCode("BUS_ELECTRONIC_2025")
                .paymentClass(PaymentClass.ELECTRONIC)
                .baseFareVnd(3000)
                .perKmVnd(450)
                .distanceBasis("GPS")
                .roundingMode(FareRoundingMode.NONE)
                .roundingUnitVnd(1)
                .legalDocumentId(1)
                .status("ACTIVE")
                .build();
        LocalDate onDate = LocalDate.of(2026, 10, 27);

        FareWeightRateResponse response = mapper.toWeightRateResponse(rule, TransportMode.BRT, onDate);

        assertThat(response.getTransportMode()).isEqualTo(TransportMode.BRT);
        assertThat(response.getOnDate()).isEqualTo(onDate);
        assertThat(response.getBaseFareVnd()).isEqualTo(3000);
        assertThat(response.getPerKmVnd()).isEqualTo(450);
    }

    @Test
    @DisplayName("UNI-62 U8 copies fareVnd and formulaDescription exactly as passed in, never recomputed")
    void u8_copiesFareVndAndFormulaDescriptionAsGiven() {
        FareRule rule = FareRule.builder()
                .fareRuleId(2)
                .fareRuleCode("METRO_ELECTRONIC_2025")
                .paymentClass(PaymentClass.ELECTRONIC)
                .baseFareVnd(8000)
                .perKmVnd(850)
                .distanceBasis("GPS")
                .roundingMode(FareRoundingMode.NONE)
                .roundingUnitVnd(1)
                .legalDocumentId(1)
                .status("ACTIVE")
                .build();
        LocalDate onDate = LocalDate.of(2026, 10, 27);

        FareQuoteResponse response = mapper.toQuoteResponse(rule, TransportMode.METRO, 700, 8595L, onDate, "8,000 + 850đ/km");

        assertThat(response.getFareVnd()).isEqualTo(8595L);
        assertThat(response.getFormulaDescription()).isEqualTo("8,000 + 850đ/km");
        assertThat(response.getFareRuleCode()).isEqualTo("METRO_ELECTRONIC_2025");
        assertThat(response.getFareRuleId()).isEqualTo(2);
        assertThat(response.getBaseFareVnd()).isEqualTo(8000);
        assertThat(response.getPerKmVnd()).isEqualTo(850);
    }
}
