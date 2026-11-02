package vn.unipass.mapper;

import java.util.List;
import org.mapstruct.Mapping;
import org.mapstruct.Mapper;
import vn.unipass.dto.response.allocation.PassAllocationLineResponse;
import vn.unipass.dto.response.allocation.PassAllocationResponse;
import vn.unipass.entity.PassAllocation;
import vn.unipass.entity.PassAllocationLine;

/** Entity to DTO for the PassAllocation interface Kiên reads. No logic, no repository. Source: UNI-32 §2 (E). */
@Mapper(componentModel = "spring")
public interface PassAllocationMapper {

    /** Copies one PassAllocationLine's columns. */
    PassAllocationLineResponse toLineResponse(PassAllocationLine line);

    /** Copies one PassAllocation's columns; lines are supplied separately (loaded by the caller). */
    @Mapping(target = "lines", source = "lines")
    PassAllocationResponse toResponse(PassAllocation allocation, List<PassAllocationLineResponse> lines);
}
