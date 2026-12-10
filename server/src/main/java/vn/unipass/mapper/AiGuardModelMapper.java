package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.domain.guard.GuardModel;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.entity.AiModelRegistry;

@Mapper(componentModel = "spring")
public interface AiGuardModelMapper {

    @Mapping(target = "mode", source = "modelCode", qualifiedByName = "modeOfCode")
    AiGuardModelResponse toResponse(AiModelRegistry model);

    // BUS or METRO from the registry code; any other code (the old FRAUD_GUARD) has no mode. Source: SPECS Q70.
    @Named("modeOfCode")
    default String modeOfCode(String modelCode) {
        return GuardModel.modeOfCode(modelCode).map(Enum::name).orElse(null);
    }
}
