package vn.unipass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.UserAccount;

/**
 * Case T100 of .vibe/UNI-13/TEST.md (premise of B48): two transactions change one account; the later commit fails on
 * RowVersion instead of overwriting. One thread, REQUIRES_NEW for the inner one, so the order is fixed.
 */
@SpringBootTest
class OptimisticLockTest {

    private static final String APPROVER = "clearing.approver.fmc@unipass.test";

    @Autowired
    private UserAccountStore accounts;

    @Autowired
    private PlatformTransactionManager transactions;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.register(registry, "unipass_optimistic_lock_test", false);
    }

    @Test
    @DisplayName("T100 a stale save fails with OptimisticLockingFailureException; the first change stays")
    void t100_staleSaveIsRejected() {
        TransactionTemplate outer = new TransactionTemplate(transactions);
        TransactionTemplate inner = new TransactionTemplate(transactions);
        inner.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Instant now = Instant.now();

        assertThatThrownBy(() -> outer.executeWithoutResult(status -> {
            UserAccount stale = accounts.findByLoginIdentifier(APPROVER).orElseThrow();
            inner.executeWithoutResult(s -> {
                UserAccount fresh = accounts.findByLoginIdentifier(APPROVER).orElseThrow();
                fresh.changePassword("$2a$04$inner", now);
                accounts.save(fresh, new AuditStamp(fresh.id(), now));
            });
            stale.changePassword("$2a$04$outer", now.plusSeconds(1));
            accounts.save(stale, new AuditStamp(stale.id(), now));
        })).isInstanceOf(OptimisticLockingFailureException.class); // B48

        String stored = new TransactionTemplate(transactions).execute(
                s -> accounts.findByLoginIdentifier(APPROVER).orElseThrow().passwordHash().orElseThrow());
        assertThat(stored).isEqualTo("$2a$04$inner");
    }
}
