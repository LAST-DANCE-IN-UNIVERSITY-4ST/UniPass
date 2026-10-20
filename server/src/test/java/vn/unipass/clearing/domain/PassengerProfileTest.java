package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.clearing.domain.error.InvalidProfile;
import vn.unipass.clearing.domain.model.PassengerProfile;

/** Unit behavior U26 of .vibe/UNI-13/TEST.md (Q-A41: date of birth not in the future). */
class PassengerProfileTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-10-20");

    @Test
    @DisplayName("U26 a date of birth of today is accepted")
    void u26_todayAccepted() {
        PassengerProfile.Details details = PassengerProfile.checkDetails("Nguyễn Văn A", TODAY, null, null, TODAY);

        assertThat(details.dateOfBirth()).isEqualTo(TODAY); // Q-A41
    }

    @Test
    @DisplayName("U26 a date of birth of tomorrow is refused")
    void u26_tomorrowRefused() {
        assertThatThrownBy(() -> PassengerProfile.checkDetails("Nguyễn Văn A", TODAY.plusDays(1), null, null, TODAY))
                .isInstanceOf(InvalidProfile.class); // Q-A41
    }
}
