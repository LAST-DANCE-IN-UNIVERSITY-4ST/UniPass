package vn.unipass.mapper;

import java.time.LocalDate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.fare.FareQuoteResponse;
import vn.unipass.dto.response.fare.FareWeightRateResponse;
import vn.unipass.entity.FareRule;
import vn.unipass.enums.TransportMode;

@Mapper(componentModel = "spring")
public interface FareMapper {

    // Flag fall and price per km of a mode on a day; transportMode and onDate come from the request, not the rule (BRT prices as BUS, 08 §1).
    @Mapping(target = "transportMode", source = "transportMode")
    @Mapping(target = "onDate", source = "onDate")
    @Mapping(target = "baseFareVnd", source = "rule.baseFareVnd")
    @Mapping(target = "perKmVnd", source = "rule.perKmVnd")
    FareWeightRateResponse toWeightRateResponse(FareRule rule, TransportMode transportMode, LocalDate onDate);

    // A priced distance under one rule; fareVnd and formulaDescription are computed by the service and only carried here (07 §4.4 C).
    @Mapping(target = "transportMode", source = "transportMode")
    @Mapping(target = "paymentClass", source = "rule.paymentClass")
    @Mapping(target = "distanceMetres", source = "distanceMetres")
    @Mapping(target = "fareVnd", source = "fareVnd")
    @Mapping(target = "fareRuleCode", source = "rule.fareRuleCode")
    @Mapping(target = "fareRuleId", source = "rule.fareRuleId")
    @Mapping(target = "baseFareVnd", source = "rule.baseFareVnd")
    @Mapping(target = "perKmVnd", source = "rule.perKmVnd")
    @Mapping(target = "onDate", source = "onDate")
    @Mapping(target = "formulaDescription", source = "formulaDescription")
    FareQuoteResponse toQuoteResponse(FareRule rule, TransportMode transportMode, Integer distanceMetres, Long fareVnd, LocalDate onDate,
            String formulaDescription);
}
