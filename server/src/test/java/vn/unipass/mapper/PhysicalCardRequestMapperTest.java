package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.card.PhysicalCardRequestResponse;
import vn.unipass.entity.PhysicalCardRequest;
import vn.unipass.enums.CardDeliveryMethod;
import vn.unipass.enums.PhysicalCardChannel;
import vn.unipass.enums.PhysicalCardRequestStatus;
import vn.unipass.enums.RequestedRiderClass;

/** UNI-32 TEST.md U10: PhysicalCardRequestMapper copies, without a Spring context. */
class PhysicalCardRequestMapperTest {

    private final PhysicalCardRequestMapper mapper = Mappers.getMapper(PhysicalCardRequestMapper.class);

    @Test
    @DisplayName("U10 copies physicalCardRequestId, requestNo, status, deliveryMethod and submittedAt")
    void u10_copiesEveryField() {
        UUID id = UUID.randomUUID();
        OffsetDateTime submittedAt = OffsetDateTime.parse("2026-11-02T08:00:00Z");
        PhysicalCardRequest request = PhysicalCardRequest.builder()
                .physicalCardRequestId(id)
                .requestNo("PCR-202611-ABCD1234")
                .channel(PhysicalCardChannel.WEB)
                .phoneNumber("0900000000")
                .idNumberHash(new byte[32])
                .photoFrontKey("a.jpg")
                .photoBackKey("b.jpg")
                .portraitKey("c.jpg")
                .requestedClass(RequestedRiderClass.STANDARD)
                .deliveryMethod(CardDeliveryMethod.PICKUP_KIM_MA)
                .status(PhysicalCardRequestStatus.SUBMITTED)
                .submittedAt(submittedAt)
                .build();

        PhysicalCardRequestResponse response = mapper.toResponse(request);

        assertThat(response.getPhysicalCardRequestId()).isEqualTo(id);
        assertThat(response.getRequestNo()).isEqualTo("PCR-202611-ABCD1234");
        assertThat(response.getStatus()).isEqualTo(PhysicalCardRequestStatus.SUBMITTED);
        assertThat(response.getDeliveryMethod()).isEqualTo(CardDeliveryMethod.PICKUP_KIM_MA);
        assertThat(response.getSubmittedAt()).isEqualTo(submittedAt);
    }
}
