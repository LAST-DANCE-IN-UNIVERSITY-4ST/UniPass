package vn.unipass.database;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.entity.MfaFactor;
import vn.unipass.entity.Payment;
import vn.unipass.entity.Role;
import vn.unipass.entity.UserAccount;
import vn.unipass.entity.UserRole;
import vn.unipass.enums.FactorType;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.repository.AccountBalanceJdbcRepository;
import vn.unipass.repository.MfaFactorRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.RoleRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.service.LedgerService;
import vn.unipass.service.SystemLogService;
import vn.unipass.validator.password.PasswordValidator;

/**
 * Test data for module Thu (UNI-26 spec 1.10, Q7): three passengers with a wallet each, so top-up, ownership and the ledger can be
 * tried by hand. Runs only when unipass.seed.wallet-demo.enabled=true (SEED_WALLET_DEMO), never in a migration. Logins use the
 * email domain and the shared password of the staff seed (UNI-26 D9); no password is written here. Existing data is never touched.
 *
 * <pre>
 * Short code  Email               Wallet     Balance   Ids (group = table: 8001 account, 8002 passenger, 8003 transit account, 8004 payment)
 * PAX-01      pax01@&lt;domain&gt;     ACTIVE     0         00000000-0000-7000-&lt;group&gt;-000000000001
 * PAX-02      pax02@&lt;domain&gt;     ACTIVE     100,000   00000000-0000-7000-&lt;group&gt;-000000000002 (payment 8004-...02)
 * PAX-03      pax03@&lt;domain&gt;     SUSPENDED  0         00000000-0000-7000-&lt;group&gt;-000000000003
 * </pre>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "unipass.seed.wallet-demo.enabled", havingValue = "true")
public class WalletDemoSeeder implements CommandLineRunner {

    // Table groups of the fixed ids (the fourth part of the UUID).
    private static final String ACCOUNT = "8001";
    private static final String PASSENGER = "8002";
    private static final String TRANSIT_ACCOUNT = "8003";
    private static final String PAYMENT = "8004";

    // Amount of the one top-up behind PAX-02, in VND.
    private static final long PAX_02_TOP_UP_VND = 100_000L;

    private static final List<SeedPassenger> PASSENGERS = List.of(
            new SeedPassenger(1, "pax01", "Hành khách thử 1 (ví 0 đồng)", "ACTIVE", 0L),
            new SeedPassenger(2, "pax02", "Hành khách thử 2 (ví có tiền)", "ACTIVE", PAX_02_TOP_UP_VND),
            new SeedPassenger(3, "pax03", "Hành khách thử 3 (ví bị khóa)", "SUSPENDED", 0L));

    private final UserAccountRepository userAccountRepository;
    private final MfaFactorRepository mfaFactorRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PaymentRepository paymentRepository;
    private final AccountBalanceJdbcRepository accountBalanceRepository;
    private final LedgerService ledgerService;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final SystemLogService systemLogService;
    private final Clock clock;
    private final String emailDomain;
    private final String password;

    public WalletDemoSeeder(UserAccountRepository userAccountRepository, MfaFactorRepository mfaFactorRepository,
            UserRoleRepository userRoleRepository, RoleRepository roleRepository, PaymentRepository paymentRepository,
            AccountBalanceJdbcRepository accountBalanceRepository, LedgerService ledgerService, JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder, SystemLogService systemLogService, Clock clock,
            @Value("${unipass.seed.staff-email-domain}") String emailDomain,
            @Value("${unipass.seed.staff-password}") String password) {
        this.userAccountRepository = userAccountRepository;
        this.mfaFactorRepository = mfaFactorRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.paymentRepository = paymentRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.ledgerService = ledgerService;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.systemLogService = systemLogService;
        this.clock = clock;
        this.emailDomain = emailDomain;
        this.password = password;
    }

    /** Fixed id of one demo row: the table group in the fourth part, the passenger number in the last. */
    public static UUID demoId(String tableGroup, int number) {
        return UUID.fromString(String.format("00000000-0000-7000-%s-%012d", tableGroup, number));
    }

    public static UUID accountId(int number) {
        return demoId(ACCOUNT, number);
    }

    public static UUID passengerId(int number) {
        return demoId(PASSENGER, number);
    }

    public static UUID transitAccountId(int number) {
        return demoId(TRANSIT_ACCOUNT, number);
    }

    public static UUID paymentId(int number) {
        return demoId(PAYMENT, number);
    }

    // Seeds the three passengers once; a second run finds PAX-01 and does nothing.
    @Override
    @Transactional
    public void run(String... args) {
        log.info("[WalletDemoSeeder.run] Checking {} demo passengers", PASSENGERS.size());
        if (emailDomain == null || emailDomain.isBlank()) {
            throw new IllegalStateException("SEED_STAFF_EMAIL_DOMAIN is required");
        }
        PasswordValidator.findViolation(password).ifPresent(reason -> {
            throw new IllegalStateException("SEED_STAFF_PASSWORD does not pass srs-01 UP-IAM-28: " + reason);
        });
        if (userAccountRepository.existsById(accountId(1))) {
            log.info("[WalletDemoSeeder.run] Demo passengers already exist, nothing to do");
            return;
        }
        Role passengerRole = roleRepository.findByRoleCode("PASSENGER")
                .orElseThrow(() -> new IllegalStateException("Missing role PASSENGER"));
        PASSENGERS.forEach(seed -> createPassenger(seed, passengerRole));
        log.info("[WalletDemoSeeder.run] Created {} demo passengers", PASSENGERS.size());
        systemLogService.log("WalletDemoSeeder", "run", "INFO", "Demo passengers created: " + PASSENGERS.size());
    }

    // One demo row: login account, profile, wallet, balance row and (for PAX-02) the top-up that funds it.
    private void createPassenger(SeedPassenger seed, Role passengerRole) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        OffsetDateTime now = OffsetDateTime.now(clock);
        String email = seed.emailLocalPart() + "@" + emailDomain.strip();
        UUID accountId = accountId(seed.number());

        userAccountRepository.saveAndFlush(UserAccount.builder()
                .userAccountId(accountId)
                .userType(UserType.PASSENGER)
                .loginIdentifier(email)
                .passwordHash(passwordEncoder.encode(password))
                .status(UserAccountStatus.ACTIVE)
                .mustChangePassword(false)
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
        mfaFactorRepository.save(MfaFactor.builder()
                .userAccountId(accountId)
                .factorType(FactorType.EMAIL_OTP)
                .destination(email)
                .isVerified(true)
                .createdBy(system)
                .updatedBy(system)
                .build());
        userRoleRepository.save(UserRole.builder()
                .userAccountId(accountId)
                .role(passengerRole)
                .validFrom(now)
                .grantedBy(system)
                .createdBy(system)
                .updatedBy(system)
                .build());
        userRoleRepository.flush();

        // Fixed ids, so these two rows are written by SQL: their entities generate the id themselves.
        jdbcTemplate.update("insert into tblPassenger (PassengerId, UserAccountId, FullName, Email, VerificationLevel, Status, "
                + "PreferredLanguage, CreatedBy, UpdatedBy) values (?, ?, ?, ?, 'EMAIL_OTP', 'ACTIVE', 'vi', ?, ?)",
                passengerId(seed.number()), accountId, seed.fullName(), email, system, system);
        jdbcTemplate.update("insert into tblTransitAccount (TransitAccountId, PassengerId, AccountType, Status, OpenedAt, "
                + "CreatedBy, UpdatedBy) values (?, ?, 'STORED_VALUE', ?, ?, ?, ?)",
                transitAccountId(seed.number()), passengerId(seed.number()), seed.walletStatus(), now, system, system);
        accountBalanceRepository.ensureRow(transitAccountId(seed.number()), now);

        if (seed.topUpVnd() > 0) {
            fundWallet(seed, now);
        }
        log.info("[WalletDemoSeeder.createPassenger] Seeded PAX-{} wallet {}", String.format("%02d", seed.number()),
                seed.walletStatus());
    }

    // The same three steps as a real top-up: payment line, ledger line, link back on the payment (spec 1.3).
    private void fundWallet(SeedPassenger seed, OffsetDateTime now) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                .paymentId(paymentId(seed.number()))
                .transitAccountId(transitAccountId(seed.number()))
                .purpose(PaymentPurpose.WALLET_TOPUP)
                .method(PaymentMethod.PAYMENT_GATEWAY)
                .direction(PaymentDirection.IN)
                .status(PaymentStatus.SUCCEEDED)
                .amountVnd(seed.topUpVnd())
                .paidAt(now)
                .createdBy(system)
                .updatedBy(system)
                .build());
        LedgerEntryRecord entry = ledgerService.post(transitAccountId(seed.number()), LedgerEntryType.TOPUP,
                LedgerDirection.CR, seed.topUpVnd(), LedgerSource.ofPayment(payment.getPaymentId()));
        payment.setLedgerEntryId(entry.ledgerEntryId());
        payment.setLedgerBusinessDate(entry.businessDate());
    }

    private record SeedPassenger(int number, String emailLocalPart, String fullName, String walletStatus, long topUpVnd) {}
}
