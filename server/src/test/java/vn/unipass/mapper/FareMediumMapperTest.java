package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.entity.FareMedium;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.MediumType;

/** UNI-62 TEST.md U3: FareMediumMapper copies all seven fields of the card, including an empty blockedAt. */
class FareMediumMapperTest {

    private final FareMediumMapper mapper = Mappers.getMapper(FareMediumMapper.class);

    @Test
    @DisplayName("UNI-62 U3 copies all seven fields; blockedAt stays empty for an ACTIVE card")
    void u3_copiesAllFieldsBlockedAtEmpty() {
        UUID fareMediumId = UUID.randomUUID();
        UUID transitAccountId = UUID.randomUUID();
        OffsetDateTime issuedAt = OffsetDateTime.parse("2026-10-01T08:00:00+07:00");
        FareMedium medium = FareMedium.builder()
                .fareMediumId(fareMediumId)
                .transitAccountId(transitAccountId)
                .mediumType(MediumType.APP_QR)
                .tokenHash(new byte[] {1, 2, 3})
                .tokenLast4("5a6b")
                .status(FareMediumStatus.ACTIVE)
                .issuedAt(issuedAt)
                .blockedAt(null)
                .build();

        FareMediumResponse response = mapper.toResponse(medium);

        assertThat(response.getFareMediumId()).isEqualTo(fareMediumId);
        assertThat(response.getTransitAccountId()).isEqualTo(transitAccountId);
        assertThat(response.getMediumType()).isEqualTo(MediumType.APP_QR);
        assertThat(response.getStatus()).isEqualTo(FareMediumStatus.ACTIVE);
        assertThat(response.getTokenLast4()).isEqualTo("5a6b");
        assertThat(response.getIssuedAt()).isEqualTo(issuedAt);
        assertThat(response.getBlockedAt()).isNull();
    }
}
