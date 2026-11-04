package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/** UNI-72 TEST.md U1: LedgerEntryMapper copies the statement fields but never a source id (Q7). */
class LedgerEntryMapperTest {

    private final LedgerEntryMapper mapper = Mappers.getMapper(LedgerEntryMapper.class);

    @Test
    @DisplayName("UNI-72 U1 copies entryType, direction, amount, balanceAfter, businessDate and postedAt")
    void u1_copiesEveryStatementField() {
        LocalDate businessDate = LocalDate.of(2026, 11, 4);
        OffsetDateTime postedAt = OffsetDateTime.parse("2026-11-04T10:00:00+07:00");
        LedgerEntryRecord record = new LedgerEntryRecord(42L, businessDate, postedAt, UUID.randomUUID(),
                LedgerEntryType.TOPUP, LedgerDirection.CR, 100_000L, 100_000L,
                LedgerSource.ofPayment(UUID.randomUUID()), null, null);

        LedgerEntryResponse response = mapper.toResponse(record);

        assertThat(response.getLedgerEntryId()).isEqualTo(42L);
        assertThat(response.getBusinessDate()).isEqualTo(businessDate);
        assertThat(response.getPostedAt()).isEqualTo(postedAt);
        assertThat(response.getEntryType()).isEqualTo(LedgerEntryType.TOPUP);
        assertThat(response.getDirection()).isEqualTo(LedgerDirection.CR);
        assertThat(response.getAmountVnd()).isEqualTo(100_000L);
        assertThat(response.getBalanceAfterVnd()).isEqualTo(100_000L);
    }

    @Test
    @DisplayName("UNI-72 U1 never exposes the source id (ride, ticket order or payment) — LedgerEntryResponse has no such field")
    void u1_neverExposesSourceId() {
        assertThat(LedgerEntryResponse.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("rideId", "ticketOrderId", "paymentId", "reversalOfLedgerEntryId");
    }
}
