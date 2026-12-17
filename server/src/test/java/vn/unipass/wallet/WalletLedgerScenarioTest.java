package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-72 TEST.md T5, T6: GET /wallets/{id}/ledger, paged and optionally bounded by [from, to] (Q7). */
class WalletLedgerScenarioTest extends WalletScenarioSupport {

    @Test
    @DisplayName("UNI-72 T5 the owner's statement is paged, newest PostedAt first, and totalElements matches the real row count")
    void t5_pagedNewestFirst() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        clock.set(Instant.parse("2026-11-01T00:00:00Z"));
        topUp(session, a.transitAccountId(), 10000).andExpect(status().isOk());
        clock.set(Instant.parse("2026-11-02T00:00:00Z"));
        topUp(session, a.transitAccountId(), 20000).andExpect(status().isOk());
        clock.set(Instant.parse("2026-11-03T00:00:00Z"));
        topUp(session, a.transitAccountId(), 30000).andExpect(status().isOk());

        getLedger(session, a.transitAccountId(), "page=0&size=10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(30000))
                .andExpect(jsonPath("$.data.items[1].amountVnd").value(20000))
                .andExpect(jsonPath("$.data.items[2].amountVnd").value(10000));
    }

    @Test
    @DisplayName("UNI-72 T6 from/to bounds the statement to lines posted in that window, excluding ones outside it")
    void t6_dateRangeFilter() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Cookie session = loginAs(a);
        clock.set(Instant.parse("2026-11-01T00:00:00Z"));
        topUp(session, a.transitAccountId(), 10000).andExpect(status().isOk());
        clock.set(Instant.parse("2026-11-02T00:00:00Z"));
        topUp(session, a.transitAccountId(), 20000).andExpect(status().isOk());
        clock.set(Instant.parse("2026-11-03T00:00:00Z"));
        topUp(session, a.transitAccountId(), 30000).andExpect(status().isOk());

        getLedger(session, a.transitAccountId(), "from=2026-11-02T00:00:00Z&to=2026-11-02T23:59:59Z")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].amountVnd").value(20000));
    }

    @Test
    @DisplayName("UNI-72 Q7 a non-owner cannot read another passenger's statement: 403, same rule as the balance")
    void t6b_nonOwnerCannotReadLedger() throws Exception {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        topUp(loginAs(a), a.transitAccountId(), 10000).andExpect(status().isOk());

        getLedger(loginAs(b), a.transitAccountId(), null).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("UNI-72 Q7 a wallet with no transactions yet returns an empty page, not an error")
    void t6c_emptyWalletReturnsEmptyPage() throws Exception {
        Wallet a = newWallet("ACTIVE");

        assertThat(storedBalance(a.transitAccountId())).isNull();
        getLedger(loginAs(a), a.transitAccountId(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.items").isEmpty());
    }
}
