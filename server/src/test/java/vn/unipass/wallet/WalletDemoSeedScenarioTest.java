package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.database.WalletDemoSeeder;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-26 TEST.md T30 and T31: the demo data of spec 1.10. These tests never write to the seeded wallets, so their result does not
 * depend on the order in which the tests run.
 */
class WalletDemoSeedScenarioTest extends WalletScenarioSupport {

    // PLAN §3: PAX-02 starts with one top-up of 100,000 VND.
    private static final long PAX_02_BALANCE_VND = 100_000L;

    @Autowired
    private WalletDemoSeeder seeder;

    @Test
    @DisplayName("UNI-26 T30 the seeder creates PAX-01 (0), PAX-02 (100,000 with payment and ledger line) and PAX-03 (suspended), and a second run adds nothing (1.10)")
    void t30_seedHasThreePassengersAndIsRepeatable() throws Exception {
        UUID pax01 = WalletDemoSeeder.transitAccountId(1);
        UUID pax02 = WalletDemoSeeder.transitAccountId(2);
        UUID pax03 = WalletDemoSeeder.transitAccountId(3);

        assertThat(rowsOfSeed()).containsExactly(3, 3, 3, 1);
        assertThat(walletStatus(pax01)).isEqualTo("ACTIVE");
        assertThat(walletStatus(pax02)).isEqualTo("ACTIVE");
        assertThat(walletStatus(pax03)).isEqualTo("SUSPENDED");
        assertThat(storedBalance(pax01)).isZero();
        assertThat(storedBalance(pax02)).isEqualTo(PAX_02_BALANCE_VND);
        assertThat(storedBalance(pax03)).isZero();
        assertThat(paymentRows(pax02)).hasSize(1);
        assertThat(ledgerRows(pax02)).hasSize(1);
        assertThat(ledgerRows(pax02).get(0)).containsEntry("entrytype", "TOPUP").containsEntry("amountvnd", PAX_02_BALANCE_VND);
        assertThat(ledger.checkBalance(pax02).matches()).isTrue();

        seeder.run();

        assertThat(rowsOfSeed()).containsExactly(3, 3, 3, 1);
        assertThat(ledgerRows(pax02)).hasSize(1);
    }

    @Test
    @DisplayName("UNI-26 T31 the demo passengers can log in: each sees only their own wallet, and PAX-03's suspended wallet refuses a top-up (1.10, 1.7, Q7)")
    void t31_demoPassengersCanLogIn() throws Exception {
        String domain = env("SEED_STAFF_EMAIL_DOMAIN");
        String password = env("SEED_STAFF_PASSWORD");
        Cookie pax01 = loginAs("pax01@" + domain, password);
        Cookie pax02 = loginAs("pax02@" + domain, password);
        Cookie pax03 = loginAs("pax03@" + domain, password);

        getBalance(pax01, WalletDemoSeeder.transitAccountId(1)).andExpect(status().isOk()).andExpect(jsonPath("$.data.balanceVnd").value(0));
        getBalance(pax02, WalletDemoSeeder.transitAccountId(2)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceVnd").value(PAX_02_BALANCE_VND));
        topUp(pax01, WalletDemoSeeder.transitAccountId(2), 100000).andExpect(status().isForbidden());
        topUp(pax03, WalletDemoSeeder.transitAccountId(3), 100000)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.WALLET_NOT_ACTIVE.getMessage()));
    }

    // Number of seed rows in tblUserAccount, tblPassenger, tblTransitAccount and tblPayment.
    private java.util.List<Integer> rowsOfSeed() {
        UUID[] accounts = {WalletDemoSeeder.accountId(1), WalletDemoSeeder.accountId(2), WalletDemoSeeder.accountId(3)};
        UUID[] passengers = {WalletDemoSeeder.passengerId(1), WalletDemoSeeder.passengerId(2), WalletDemoSeeder.passengerId(3)};
        UUID[] wallets = {WalletDemoSeeder.transitAccountId(1), WalletDemoSeeder.transitAccountId(2), WalletDemoSeeder.transitAccountId(3)};
        return java.util.List.of(
                count("tblUserAccount", "UserAccountId", accounts),
                count("tblPassenger", "PassengerId", passengers),
                count("tblTransitAccount", "TransitAccountId", wallets),
                count("tblPayment", "PaymentId", new UUID[] {WalletDemoSeeder.paymentId(2)}));
    }

    private int count(String table, String column, UUID[] ids) {
        String marks = String.join(", ", java.util.Collections.nCopies(ids.length, "?"));
        Integer count = admin().queryForObject("select count(*) from " + table + " where " + column + " in (" + marks + ")", Integer.class, (Object[]) ids);
        return count == null ? 0 : count;
    }

    private String walletStatus(UUID transitAccountId) {
        return admin().queryForObject("select Status from tblTransitAccount where TransitAccountId = ?", String.class, transitAccountId);
    }
}
