package vn.unipass.database;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.entity.MfaFactor;
import vn.unipass.entity.Payment;
import vn.unipass.entity.Role;
import vn.unipass.entity.UserAccount;
import vn.unipass.entity.UserRole;
import vn.unipass.enums.FactorType;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.MediumType;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.repository.AccountBalanceJdbcRepository;
import vn.unipass.repository.MfaFactorRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.RoleRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.SystemLogService;
import vn.unipass.validator.password.PasswordValidator;

/**
 * Optional one-off demo passenger (email + wallet top-up + APP_QR). Enabled by {@code SEED_DEMO_PASSENGER=true}.
 * Password and email come from env only — never hard-code secrets in source.
 */
@Slf4j
@Component
@Order(200)
@ConditionalOnProperty(name = "unipass.seed.demo-passenger.enabled", havingValue = "true")
public class NamedDemoPassengerSeeder implements CommandLineRunner {

    private static final UUID ACCOUNT_ID = UUID.fromString("00000000-0000-7000-9001-000000000001");
    private static final UUID PASSENGER_ID = UUID.fromString("00000000-0000-7000-9002-000000000001");
    private static final UUID TRANSIT_ACCOUNT_ID = UUID.fromString("00000000-0000-7000-9003-000000000001");
    private static final UUID PAYMENT_ID = UUID.fromString("00000000-0000-7000-9004-000000000001");

    private final UserAccountRepository userAccountRepository;
    private final MfaFactorRepository mfaFactorRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PaymentRepository paymentRepository;
    private final AccountBalanceJdbcRepository accountBalanceRepository;
    private final LedgerService ledgerService;
    private final FareMediumService fareMediumService;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final SystemLogService systemLogService;
    private final Clock clock;
    private final String email;
    private final String fullName;
    private final String password;
    private final long balanceVnd;

    public NamedDemoPassengerSeeder(
            UserAccountRepository userAccountRepository,
            MfaFactorRepository mfaFactorRepository,
            UserRoleRepository userRoleRepository,
            RoleRepository roleRepository,
            PaymentRepository paymentRepository,
            AccountBalanceJdbcRepository accountBalanceRepository,
            LedgerService ledgerService,
            FareMediumService fareMediumService,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            SystemLogService systemLogService,
            Clock clock,
            @Value("${unipass.seed.demo-passenger.email}") String email,
            @Value("${unipass.seed.demo-passenger.full-name}") String fullName,
            @Value("${unipass.seed.demo-passenger.password}") String password,
            @Value("${unipass.seed.demo-passenger.balance-vnd}") long balanceVnd) {
        this.userAccountRepository = userAccountRepository;
        this.mfaFactorRepository = mfaFactorRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.paymentRepository = paymentRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.ledgerService = ledgerService;
        this.fareMediumService = fareMediumService;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.systemLogService = systemLogService;
        this.clock = clock;
        this.email = email;
        this.fullName = fullName;
        this.password = password;
        this.balanceVnd = balanceVnd;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String login = email == null ? "" : email.strip().toLowerCase();
        if (login.isEmpty() || fullName == null || fullName.isBlank()) {
            throw new IllegalStateException("SEED_DEMO_PASSENGER_EMAIL and SEED_DEMO_PASSENGER_FULL_NAME are required");
        }
        PasswordValidator.findViolation(password).ifPresent(reason -> {
            throw new IllegalStateException("SEED_DEMO_PASSENGER_PASSWORD does not pass srs-01 UP-IAM-28: " + reason);
        });
        if (balanceVnd < 0) {
            throw new IllegalStateException("SEED_DEMO_PASSENGER_BALANCE_VND must be >= 0");
        }
        var existing = userAccountRepository.findByLoginIdentifier(login);
        if (existing.isPresent() || userAccountRepository.existsById(ACCOUNT_ID)) {
            UUID existingAccountId = existing.map(UserAccount::getUserAccountId).orElse(ACCOUNT_ID);
            syncDemoLoginCredentials(existingAccountId, login);
            ensureExistingDemoPassenger(existingAccountId, login);
            return;
        }

        Role passengerRole = roleRepository.findByRoleCode("PASSENGER")
                .orElseThrow(() -> new IllegalStateException("Missing role PASSENGER"));
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        OffsetDateTime now = OffsetDateTime.now(clock);

        userAccountRepository.saveAndFlush(UserAccount.builder()
                .userAccountId(ACCOUNT_ID)
                .userType(UserType.PASSENGER)
                .loginIdentifier(login)
                .passwordHash(passwordEncoder.encode(password))
                .status(UserAccountStatus.ACTIVE)
                .mustChangePassword(false)
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());
        mfaFactorRepository.save(MfaFactor.builder()
                .userAccountId(ACCOUNT_ID)
                .factorType(FactorType.EMAIL_OTP)
                .destination(login)
                .isVerified(true)
                .createdBy(system)
                .updatedBy(system)
                .build());
        userRoleRepository.save(UserRole.builder()
                .userAccountId(ACCOUNT_ID)
                .role(passengerRole)
                .validFrom(now)
                .grantedBy(system)
                .createdBy(system)
                .updatedBy(system)
                .build());
        userRoleRepository.flush();

        jdbcTemplate.update(
                "insert into tblPassenger (PassengerId, UserAccountId, FullName, Email, VerificationLevel, Status, "
                        + "PreferredLanguage, CreatedBy, UpdatedBy) values (?, ?, ?, ?, 'COUNTER_VERIFIED', 'ACTIVE', 'vi', ?, ?)",
                PASSENGER_ID, ACCOUNT_ID, fullName.strip(), login, system, system);
        jdbcTemplate.update(
                "insert into tblTransitAccount (TransitAccountId, PassengerId, AccountType, Status, OpenedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'STORED_VALUE', 'ACTIVE', ?, ?, ?)",
                TRANSIT_ACCOUNT_ID, PASSENGER_ID, now, system, system);
        accountBalanceRepository.ensureRow(TRANSIT_ACCOUNT_ID, now);

        if (balanceVnd > 0) {
            Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                    .paymentId(PAYMENT_ID)
                    .transitAccountId(TRANSIT_ACCOUNT_ID)
                    .purpose(PaymentPurpose.WALLET_TOPUP)
                    .method(PaymentMethod.PAYMENT_GATEWAY)
                    .direction(PaymentDirection.IN)
                    .status(PaymentStatus.SUCCEEDED)
                    .amountVnd(balanceVnd)
                    .paidAt(now)
                    .createdBy(system)
                    .updatedBy(system)
                    .build());
            LedgerEntryRecord entry = ledgerService.post(
                    TRANSIT_ACCOUNT_ID,
                    LedgerEntryType.TOPUP,
                    LedgerDirection.CR,
                    balanceVnd,
                    LedgerSource.ofPayment(payment.getPaymentId()));
            payment.setLedgerEntryId(entry.ledgerEntryId());
            payment.setLedgerBusinessDate(entry.businessDate());
        }

        fareMediumService.activateCard(TRANSIT_ACCOUNT_ID, MediumType.APP_QR, null);
        log.info("[NamedDemoPassengerSeeder.run] Seeded demo passenger {} with wallet {} VND and APP_QR", login, balanceVnd);
        systemLogService.log("NamedDemoPassengerSeeder", "run", "INFO", "Demo passenger seeded: " + login);
    }

    /** Keeps demo login/password aligned with SEED_DEMO_PASSENGER_* when the fixed demo account already exists. */
    private void syncDemoLoginCredentials(UUID userAccountId, String login) {
        userAccountRepository.findById(userAccountId).ifPresent(account -> {
            boolean changed = false;
            if (!login.equalsIgnoreCase(account.getLoginIdentifier())) {
                account.setLoginIdentifier(login);
                changed = true;
            }
            if (password != null && !password.isBlank()) {
                account.setPasswordHash(passwordEncoder.encode(password));
                changed = true;
            }
            if (changed) {
                account.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
                userAccountRepository.save(account);
                log.info("[NamedDemoPassengerSeeder.run] Synced demo credentials for {}", login);
            }
        });
    }

    /** Account already registered (e.g. via /register): attach APP_QR and top up to the configured balance when short. */
    private void ensureExistingDemoPassenger(UUID userAccountId, String login) {
        var passenger = jdbcTemplate.query(
                "select p.PassengerId from tblPassenger p where p.UserAccountId = ?",
                (rs, rowNum) -> (UUID) rs.getObject(1),
                userAccountId);
        if (passenger.isEmpty()) {
            log.info("[NamedDemoPassengerSeeder.run] Demo login {} exists without passenger profile, skip", login);
            return;
        }
        var transit = jdbcTemplate.query(
                "select ta.TransitAccountId from tblTransitAccount ta where ta.PassengerId = ? and ta.Status <> 'CLOSED' order by ta.OpenedAt desc limit 1",
                (rs, rowNum) -> (UUID) rs.getObject(1),
                passenger.getFirst());
        if (transit.isEmpty()) {
            log.info("[NamedDemoPassengerSeeder.run] Demo login {} has no open wallet, skip", login);
            return;
        }
        UUID transitAccountId = transit.getFirst();
        OffsetDateTime now = OffsetDateTime.now(clock);
        accountBalanceRepository.ensureRow(transitAccountId, now);
        Long current = jdbcTemplate.query(
                "select ab.BalanceVnd from tblAccountBalance ab where ab.TransitAccountId = ?",
                (rs, rowNum) -> rs.getLong(1),
                transitAccountId).stream().findFirst().orElse(0L);
        long need = balanceVnd - current;
        if (need > 0) {
            UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
            Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                    .paymentId(UUID.randomUUID())
                    .transitAccountId(transitAccountId)
                    .purpose(PaymentPurpose.WALLET_TOPUP)
                    .method(PaymentMethod.PAYMENT_GATEWAY)
                    .direction(PaymentDirection.IN)
                    .status(PaymentStatus.SUCCEEDED)
                    .amountVnd(need)
                    .paidAt(now)
                    .createdBy(system)
                    .updatedBy(system)
                    .build());
            LedgerEntryRecord entry = ledgerService.post(
                    transitAccountId,
                    LedgerEntryType.TOPUP,
                    LedgerDirection.CR,
                    need,
                    LedgerSource.ofPayment(payment.getPaymentId()));
            payment.setLedgerEntryId(entry.ledgerEntryId());
            payment.setLedgerBusinessDate(entry.businessDate());
            log.info("[NamedDemoPassengerSeeder.run] Topped up existing demo passenger {} by {} VND", login, need);
        }
        Integer cards = jdbcTemplate.queryForObject(
                "select count(*) from tblFareMedium fm where fm.TransitAccountId = ? and fm.MediumType = 'APP_QR' and fm.Status = 'ACTIVE'",
                Integer.class,
                transitAccountId);
        if (cards != null && cards > 0) {
            log.info("[NamedDemoPassengerSeeder.run] Demo passenger {} ready (wallet + APP_QR)", login);
            return;
        }
        fareMediumService.activateCard(transitAccountId, MediumType.APP_QR, null);
        log.info("[NamedDemoPassengerSeeder.run] Attached APP_QR to existing demo passenger {}", login);
        systemLogService.log("NamedDemoPassengerSeeder", "run", "INFO", "APP_QR/wallet ensured for existing: " + login);
    }
}
