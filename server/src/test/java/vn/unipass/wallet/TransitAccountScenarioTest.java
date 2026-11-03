package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.response.wallet.TransitAccountResponse;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.enums.TransitAccountType;
import vn.unipass.service.PassengerAccountService;

/** UNI-38 TEST.md T1 to T3: PassengerAccountService.findMine(), called as the passenger would (no login, no HTTP). */
class TransitAccountScenarioTest extends TicketSalesScenarioSupport {

    @Autowired
    private PassengerAccountService passengerAccounts;

    @Test
    @DisplayName("UNI-38 T1 findMine opens a new STORED_VALUE, ACTIVE account when the passenger has none yet (Q1, Q6)")
    void t1_opensAccountWhenNoneExists() throws Exception {
        Wallet passenger = newPassengerWithoutAccount();

        TransitAccountResponse account = asRider(passenger, passengerAccounts::findMine);

        assertThat(account.getAccountType()).isEqualTo(TransitAccountType.STORED_VALUE);
        assertThat(account.getStatus()).isEqualTo(TransitAccountStatus.ACTIVE);
        List<Map<String, Object>> rows = admin().queryForList(
                "select * from tblTransitAccount where PassengerId = ?", passenger.passengerId());
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("transitaccountid", account.getTransitAccountId());
    }

    @Test
    @DisplayName("UNI-38 T2 calling findMine again returns the same account, without opening a second one")
    void t2_secondCallReturnsSameAccountNoDuplicate() throws Exception {
        Wallet passenger = newPassengerWithoutAccount();
        TransitAccountResponse first = asRider(passenger, passengerAccounts::findMine);

        TransitAccountResponse second = asRider(passenger, passengerAccounts::findMine);

        assertThat(second.getTransitAccountId()).isEqualTo(first.getTransitAccountId());
        Long count = admin().queryForObject(
                "select count(*) from tblTransitAccount where PassengerId = ?", Long.class, passenger.passengerId());
        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("UNI-38 T3 findMine of a passenger who already has an account returns it, opens no new one")
    void t3_existingAccountIsReturnedAsIs() throws Exception {
        Wallet passenger = newWallet("ACTIVE");

        TransitAccountResponse account = asRider(passenger, passengerAccounts::findMine);

        assertThat(account.getTransitAccountId()).isEqualTo(passenger.transitAccountId());
        Long count = admin().queryForObject(
                "select count(*) from tblTransitAccount where PassengerId = ?", Long.class, passenger.passengerId());
        assertThat(count).isEqualTo(1L);
    }
}
