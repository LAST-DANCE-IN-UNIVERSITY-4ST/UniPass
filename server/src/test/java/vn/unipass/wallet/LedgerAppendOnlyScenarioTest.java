package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.ledger.LedgerEntryRecord;

/** UNI-26 TEST.md T7 (one transaction) and T8 (no UPDATE or DELETE on the ledger), which need their own database fixtures. */
class LedgerAppendOnlyScenarioTest extends WalletScenarioSupport {

    // A test trigger that makes every ledger INSERT fail; dropped after each test so it never reaches another test.
    @AfterEach
    void dropFailingTrigger() {
        admin().execute("drop trigger if exists TRG_test_fail_ledger_insert on tblLedgerEntry");
        admin().execute("drop function if exists unipass_test_fail_ledger_insert()");
    }

    @Test
    @DisplayName("UNI-26 T7 when the ledger line cannot be written, the payment and the balance change are cancelled too (1.1)")
    void t7_failureCancelsPaymentAndBalance() throws Exception {
        Wallet a = newWallet("ACTIVE");
        setBalance(a.transitAccountId(), 0, 0);
        admin().execute("create function unipass_test_fail_ledger_insert() returns trigger language plpgsql as "
                + "$$ begin raise exception 'test: ledger insert fails'; end; $$");
        admin().execute("create trigger TRG_test_fail_ledger_insert before insert on tblLedgerEntry "
                + "for each row execute function unipass_test_fail_ledger_insert()");

        topUp(loginAs(a), a.transitAccountId(), 100000).andExpect(status().is5xxServerError());

        assertThat(paymentRows(a.transitAccountId())).isEmpty();
        assertThat(ledgerRows(a.transitAccountId())).isEmpty();
        assertThat(storedBalance(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-26 T8a the application role cannot UPDATE or DELETE a ledger line (1.5, V13)")
    void t8a_applicationRoleIsRefused() {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord line = topUpThroughLedger(a.transitAccountId(), 100000);

        assertThatThrownBy(() -> appRole().update("update tblLedgerEntry set AmountVnd = 1 where LedgerEntryId = ?", line.ledgerEntryId()))
                .rootCause().hasMessageContaining("permission denied");
        assertThatThrownBy(() -> appRole().update("delete from tblLedgerEntry where LedgerEntryId = ?", line.ledgerEntryId()))
                .rootCause().hasMessageContaining("permission denied");

        assertUntouched(a, line);
    }

    @Test
    @DisplayName("UNI-26 T8b even the owner cannot UPDATE or DELETE a ledger line: the trigger refuses (1.5, V09)")
    void t8b_triggerRefusesTheOwner() {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord line = topUpThroughLedger(a.transitAccountId(), 100000);

        assertThatThrownBy(() -> admin().update("update tblLedgerEntry set AmountVnd = 1 where LedgerEntryId = ?", line.ledgerEntryId()))
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> admin().update("delete from tblLedgerEntry where LedgerEntryId = ?", line.ledgerEntryId()))
                .hasMessageContaining("append-only");

        assertUntouched(a, line);
    }

    private void assertUntouched(Wallet wallet, LedgerEntryRecord line) {
        List<Map<String, Object>> lines = ledgerRows(wallet.transitAccountId());
        assertThat(lines).hasSize(1);
        assertThat(lines.get(0)).containsEntry("ledgerentryid", line.ledgerEntryId()).containsEntry("amountvnd", 100000L);
    }
}
