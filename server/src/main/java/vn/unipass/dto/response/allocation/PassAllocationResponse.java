package vn.unipass.dto.response.allocation;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.enums.PassAllocationStatus;

/** One ticket's window and its route lines, for the PassAllocation interface Kiên reads. Source: V11 tblPassAllocation. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassAllocationResponse {

    UUID passAllocationId;
    UUID passengerTicketId;
    LocalDate windowStart;
    LocalDate windowEnd;
    Long pricePaidVnd;
    Long totalWeightMilli;
    AllocationBucket allocationBucket;
    PassAllocationStatus status;
    List<PassAllocationLineResponse> lines;
}
