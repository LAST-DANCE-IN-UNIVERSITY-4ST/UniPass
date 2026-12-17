package vn.unipass.dto.response.allocation;

import lombok.*;
import lombok.experimental.FieldDefaults;

/** One route's share of a window, for the PassAllocation interface Kiên reads. Source: V11 tblPassAllocationLine. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassAllocationLineResponse {

    Integer routeId;
    Integer organizationId;
    Short modeId;
    Integer boardingsCount;
    Long totalDistanceM;
    Long weightMilli;
    Long allocatedAmountVnd;
}
