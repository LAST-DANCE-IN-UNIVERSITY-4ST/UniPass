package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.entity.AiModelRegistry;

@Mapper(componentModel = "spring")
public interface AiGuardModelMapper {

    AiGuardModelResponse toResponse(AiModelRegistry model);
}
