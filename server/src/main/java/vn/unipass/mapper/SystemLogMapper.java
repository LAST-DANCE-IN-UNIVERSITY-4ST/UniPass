package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.log.SystemLogResponse;
import vn.unipass.entity.SystemLog;

@Mapper(componentModel = "spring")
public interface SystemLogMapper {

    @Mapping(target = "feature", expression = "java(vn.unipass.service.calculator.SystemLogFeature.codeOf(log.getServiceName()))")
    SystemLogResponse toResponse(SystemLog log);
}
