package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.entity.AccountBalance;

/** UNI-62 TEST.md U1, U2: WalletMapper copies the balance and the ledger entry id, without a Spring context. */
class WalletMapperTest {

    private final WalletMapper mapper = Mappers.getMapper(WalletMapper.class);

    @Test
    @DisplayName("UNI-62 U1 copies balance, overdraft limit, updatedAt and ledgerEntryId")
    void u1_copiesEveryField() {
        UUID transitAccountId = UUID.randomUUID();
        OffsetDateTime updatedAt = OffsetDateTime.parse("2026-10-30T10:00:00+07:00");
        AccountBalance balance = AccountBalance.builder()
                .transitAccountId(transitAccountId)
                .balanceVnd(120_000L)
                .overdraftLimitVnd(50_000L)
                .updatedAt(updatedAt)
                .build();

        WalletBalanceResponse response = mapper.toBalanceResponse(balance, 77L);

        assertThat(response.getTransitAccountId()).isEqualTo(transitAccountId);
        assertThat(response.getBalanceVnd()).isEqualTo(120_000L);
        assertThat(response.getOverdraftLimitVnd()).isEqualTo(50_000L);
        assertThat(response.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(response.getLedgerEntryId()).isEqualTo(77L);
    }

    @Test
    @DisplayName("UNI-62 U2 a null ledgerEntryId stays null, not a value from another field")
    void u2_nullLedgerEntryIdStaysNull() {
        AccountBalance balance = AccountBalance.builder()
                .transitAccountId(UUID.randomUUID())
                .balanceVnd(0L)
                .overdraftLimitVnd(0L)
                .updatedAt(OffsetDateTime.parse("2026-10-30T10:00:00+07:00"))
                .build();

        WalletBalanceResponse response = mapper.toBalanceResponse(balance, null);

        assertThat(response.getLedgerEntryId()).isNull();
    }
}
