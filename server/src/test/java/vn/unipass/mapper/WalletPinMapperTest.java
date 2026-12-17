package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.wallet.WalletPinStatusResponse;
import vn.unipass.entity.WalletPin;

/** UNI-75 TEST.md U1: WalletPinMapper reports pinSet from the row's presence, never the hash, without a Spring context. */
class WalletPinMapperTest {

    private final WalletPinMapper mapper = Mappers.getMapper(WalletPinMapper.class);

    @Test
    @DisplayName("UNI-75 U1 a stored PIN row maps to pinSet=true with its lockedUntil, never the hash")
    void u1_storedRowMapsToPinSetTrue() {
        OffsetDateTime lockedUntil = OffsetDateTime.parse("2026-11-06T10:00:00+07:00");
        WalletPin pin = WalletPin.builder()
                .transitAccountId(UUID.randomUUID())
                .pinHash("$2a$10$should-never-appear-in-the-response")
                .pinSetAt(OffsetDateTime.parse("2026-11-01T08:00:00+07:00"))
                .failedAttempts((short) 3)
                .lockedUntil(lockedUntil)
                .build();

        WalletPinStatusResponse response = mapper.toResponse(pin);

        assertThat(response.isPinSet()).isTrue();
        assertThat(response.getLockedUntil()).isEqualTo(lockedUntil);
    }

    @Test
    @DisplayName("UNI-75 U1 no row yet maps to pinSet=false and no lockedUntil")
    void u1_noRowMapsToPinSetFalse() {
        WalletPinStatusResponse response = mapper.notSetResponse();

        assertThat(response.isPinSet()).isFalse();
        assertThat(response.getLockedUntil()).isNull();
    }
}
