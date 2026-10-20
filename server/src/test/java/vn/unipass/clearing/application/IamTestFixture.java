package vn.unipass.clearing.application;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.unipass.clearing.adapter.crypto.BcryptPasswordHasher;
import vn.unipass.clearing.adapter.crypto.HmacOtpHasher;
import vn.unipass.clearing.adapter.crypto.NimbusAccessTokenIssuer;
import vn.unipass.clearing.adapter.crypto.NimbusResetTokenService;
import vn.unipass.clearing.adapter.crypto.SharedPhoneProtector;
import vn.unipass.clearing.adapter.crypto.UuidV7IdGenerator;
import vn.unipass.clearing.application.port.CurrentSession;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.OtpCodeGenerator;
import vn.unipass.clearing.application.port.OtpSender;
import vn.unipass.clearing.application.port.PassengerProfileStore;
import vn.unipass.clearing.application.port.PhoneProtector;
import vn.unipass.clearing.application.port.RoleStore;
import vn.unipass.clearing.application.port.StaffStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.application.usecase.AccountLookup;
import vn.unipass.clearing.application.usecase.AuthZService;
import vn.unipass.clearing.application.usecase.AuthenticateSession;
import vn.unipass.clearing.application.usecase.CompleteStaffSignIn;
import vn.unipass.clearing.application.usecase.ContactUsage;
import vn.unipass.clearing.application.usecase.GetPassengerProfile;
import vn.unipass.clearing.application.usecase.OtpChallenges;
import vn.unipass.clearing.application.usecase.PassengerAccounts;
import vn.unipass.clearing.application.usecase.RegisterPassenger;
import vn.unipass.clearing.application.usecase.RequestPasswordReset;
import vn.unipass.clearing.application.usecase.ResetPassword;
import vn.unipass.clearing.application.usecase.SavePassengerProfile;
import vn.unipass.clearing.application.usecase.SeedStaffAccounts;
import vn.unipass.clearing.application.usecase.SessionStarter;
import vn.unipass.clearing.application.usecase.SessionUser;
import vn.unipass.clearing.application.usecase.StaffSeed;
import vn.unipass.clearing.application.usecase.StartContactLink;
import vn.unipass.clearing.application.usecase.StartSignIn;
import vn.unipass.clearing.application.usecase.VerifyContactLink;
import vn.unipass.clearing.application.usecase.VerifyPassengerRegistration;
import vn.unipass.clearing.application.usecase.VerifyPasswordReset;
import vn.unipass.clearing.config.AuthProperties;
import vn.unipass.clearing.config.OtpProperties;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.DataScope;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.RoleScopeType;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.shared.crypto.PhoneCrypto;
import vn.unipass.shared.crypto.PiiProperties;

/**
 * Real use cases wired to in-memory ports, a hand-set clock, and the real BCrypt, HMAC and JWT adapters.
 * Seed data copies PLAN §3 (roles, permissions, organizations) and PLAN §4 (staff accounts). Source: docs/agent/unit-test.md §4.
 */
final class IamTestFixture {

    static final String TEST_KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    static final String TEST_KEY_2 = Base64.getEncoder().encodeToString("fedcba9876543210fedcba9876543210".getBytes());
    static final String DEV_MAILBOX = "dev-box@unipass.test";
    static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");

    static final int FMC = 1;
    static final int SXD_HN = 2;
    static final int STC_HN = 3;
    static final int TRANSERCO = 4;
    static final int HANOI_METRO = 5;

    /** The eleven staff accounts of PLAN §4. */
    static final List<StaffSeed> PLAN_SEEDS = List.of(
            new StaffSeed("sysadmin.fmc@unipass.test", "FMC-SYSADMIN", "Quản trị hệ thống", "Quản trị hệ thống", "FMC", "SYS_ADMIN"),
            new StaffSeed("clearing.operator.fmc@unipass.test", "FMC-CLEARING-OPERATOR", "Người lập", "Lập", "FMC", "CLEARING_OPERATOR"),
            new StaffSeed("clearing.approver.fmc@unipass.test", "FMC-CLEARING-APPROVER", "Người duyệt 1", "Duyệt", "FMC", "CLEARING_APPROVER"),
            new StaffSeed("support.agent.fmc@unipass.test", "FMC-SUPPORT-AGENT", "CSKH", "CSKH", "FMC", "SUPPORT_AGENT"),
            new StaffSeed("auditor.fmc@unipass.test", "FMC-AUDITOR", "Kiểm toán", "Kiểm toán", "FMC", "AUDITOR"),
            new StaffSeed("regulator.approver.sxd@unipass.test", "SXD-REGULATOR-APPROVER", "Duyệt 2", "Duyệt 2", "SXD_HN", "REGULATOR_APPROVER"),
            new StaffSeed("finance.viewer.stc@unipass.test", "STC-FINANCE-VIEWER", "Trợ giá", "Trợ giá", "STC_HN", "FINANCE_VIEWER"),
            new StaffSeed("accountant.transerco@unipass.test", "TRANSERCO-ACCOUNTANT", "Kế toán", "Kế toán", "TRANSERCO", "OPERATOR_ACCOUNTANT"),
            new StaffSeed("staff.transerco@unipass.test", "TRANSERCO-STAFF", "Quầy", "Quầy", "TRANSERCO", "OPERATOR_STAFF"),
            new StaffSeed("accountant.metro@unipass.test", "METRO-ACCOUNTANT", "Kế toán", "Kế toán", "HANOI_METRO", "OPERATOR_ACCOUNTANT"),
            new StaffSeed("staff.metro@unipass.test", "METRO-STAFF", "Quầy", "Quầy", "HANOI_METRO", "OPERATOR_STAFF"));

    final MutableClock clock = new MutableClock(T0);
    final Accounts accounts = new Accounts();
    final Factors factors = new Factors();
    final Staff staff = new Staff();
    final Roles roles = new Roles();
    final SentOtps sent = new SentOtps();
    final FixedSession session = new FixedSession();
    final AuthProperties authProperties = new AuthProperties(TEST_KEY, Duration.ofMinutes(15), Duration.ofMinutes(10));
    final PhoneCrypto phoneCrypto = new PhoneCrypto(new PiiProperties(TEST_KEY, TEST_KEY_2));
    final Profiles profiles = new Profiles(new SharedPhoneProtector(phoneCrypto));
    final NimbusJwtDecoder decoder;

    final StartSignIn startSignIn;
    final CompleteStaffSignIn completeStaffSignIn;
    final NimbusResetTokenService resetTokens;
    final RequestPasswordReset requestPasswordReset;
    final VerifyPasswordReset verifyPasswordReset;
    final ResetPassword resetPassword;
    final RegisterPassenger registerPassenger;
    final VerifyPassengerRegistration verifyPassengerRegistration;
    final SavePassengerProfile saveProfile;
    final GetPassengerProfile getProfile;
    final StartContactLink startContactLink;
    final VerifyContactLink verifyContactLink;
    final AuthenticateSession authenticateSession;
    final AuthZService authZ;
    final SeedStaffAccounts seedStaffAccounts;

    IamTestFixture() {
        var key = new SecretKeySpec(authProperties.jwtKeyBytes(), "HmacSHA256");
        decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        var tokens = new NimbusAccessTokenIssuer(encoder, authProperties, clock);
        var timedDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        var timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        timedDecoder.setJwtValidator(timestamps);
        resetTokens = new NimbusResetTokenService(encoder, timedDecoder, authProperties, clock);
        var passwords = new BcryptPasswordHasher(new BCryptPasswordEncoder(4));
        var otpHasher = new HmacOtpHasher(new OtpProperties(TEST_KEY, DEV_MAILBOX, "noreply@unipass.test"));
        var ids = new UuidV7IdGenerator(clock);
        var otp = new OtpChallenges(factors, new CountingCodes(), otpHasher, sent);
        var sessions = new SessionStarter(accounts, roles, staff, tokens);
        var lookup = new AccountLookup(accounts, factors);
        var contacts = new ContactUsage(accounts, factors, profiles);
        var passengers = new PassengerAccounts(accounts, factors);
        startSignIn = new StartSignIn(lookup, accounts, factors, passwords, otp, sessions, clock);
        completeStaffSignIn = new CompleteStaffSignIn(accounts, factors, otp, sessions, clock);
        requestPasswordReset = new RequestPasswordReset(lookup, factors, otp, clock);
        verifyPasswordReset = new VerifyPasswordReset(lookup, factors, otp, resetTokens, clock);
        resetPassword = new ResetPassword(accounts, passwords, resetTokens, clock);
        registerPassenger = new RegisterPassenger(accounts, factors, passwords, otp, contacts, ids, clock);
        verifyPassengerRegistration = new VerifyPassengerRegistration(accounts, factors, roles, otp, contacts, sessions,
                clock);
        saveProfile = new SavePassengerProfile(passengers, profiles, ids, clock);
        getProfile = new GetPassengerProfile(passengers, profiles);
        startContactLink = new StartContactLink(passengers, factors, contacts, otp, ids, clock);
        verifyContactLink = new VerifyContactLink(passengers, factors, contacts, profiles, otp, clock);
        authenticateSession = new AuthenticateSession(accounts, roles, staff, clock);
        authZ = new AuthZService(session);
        seedStaffAccounts = new SeedStaffAccounts(accounts, staff, factors, roles, passwords, ids, clock);
    }

    /** Seeds PLAN §4 with the .env.example password. */
    void seedPlanStaff() {
        seedStaffAccounts.seed(PLAN_SEEDS, "Password@123");
    }

    /** Registers and verifies a passenger through the real flow (steps 1–3). */
    UserAccount activePassenger(RegistrationMethod method, String identifier, String password) {
        registerPassenger.register(method, identifier, password);
        verifyPassengerRegistration.verify(method, identifier, sent.last().code());
        return accounts.byIdentifier(method.normalize(identifier)).orElseThrow();
    }

    /** Forgot password steps 1–2 through the real flow: request a code, verify it, return the reset token value. */
    String resetToken(String identifier) {
        requestPasswordReset.request(identifier);
        return verifyPasswordReset.verify(identifier, sent.last().code()).value();
    }

    /** Decodes a token issued by the fixture without checking its time. */
    Jwt decode(String token) {
        return decoder.decode(token);
    }

    // ----- fakes -----

    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void set(Instant instant) {
            now = instant;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    static final class Accounts implements UserAccountStore {
        private final Map<UUID, UserAccount> rows = new HashMap<>();

        @Override
        public Optional<UserAccount> findByLoginIdentifier(String loginIdentifier) {
            return byIdentifier(loginIdentifier);
        }

        Optional<UserAccount> byIdentifier(String loginIdentifier) {
            return rows.values().stream()
                    .filter(a -> a.loginIdentifier().equalsIgnoreCase(loginIdentifier))
                    .findFirst();
        }

        @Override
        public Optional<UserAccount> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public void save(UserAccount account, AuditStamp stamp) {
            rows.put(account.id(), account);
        }

        long count() {
            return rows.size();
        }
    }

    static final class Factors implements MfaFactorStore {
        private final Map<UUID, MfaFactor> rows = new HashMap<>();

        @Override
        public Optional<MfaFactor> find(UUID userAccountId, FactorType factorType) {
            return rows.values().stream()
                    .filter(f -> f.userAccountId().equals(userAccountId) && f.factorType() == factorType)
                    .findFirst();
        }

        @Override
        public Optional<MfaFactor> findVerifiedByDestination(FactorType factorType, String destination) {
            return rows.values().stream()
                    .filter(f -> f.factorType() == factorType && f.verified()
                            && f.destination().map(destination::equals).orElse(false))
                    .findFirst();
        }

        @Override
        public void save(MfaFactor factor, AuditStamp stamp) {
            rows.put(factor.id(), factor);
        }
    }

    /** Stored row as tblPassenger would hold it: the phone only as cipher text and hash. */
    record StoredProfile(PassengerProfile withoutPhone, byte[] phoneEnc, byte[] phoneHash) {
    }

    /** Profile store that encrypts and hashes the phone through the real PhoneProtector. */
    static final class Profiles implements PassengerProfileStore {
        private final PhoneProtector phones;
        final Map<UUID, StoredProfile> rows = new HashMap<>();

        Profiles(PhoneProtector phones) {
            this.phones = phones;
        }

        @Override
        public Optional<PassengerProfile> findByAccount(UUID userAccountId) {
            return Optional.ofNullable(rows.get(userAccountId)).map(r -> {
                PassengerProfile p = r.withoutPhone();
                String phone = r.phoneEnc() == null ? null : phones.decrypt(r.phoneEnc());
                return new PassengerProfile(p.passengerId(), p.userAccountId(), p.fullName(),
                        p.dateOfBirth().orElse(null), p.gender().orElse(null), p.preferredLanguage(),
                        p.email().orElse(null), phone, p.verificationLevel());
            });
        }

        @Override
        public void save(PassengerProfile p, AuditStamp stamp) {
            String phone = p.phoneE164().orElse(null);
            PassengerProfile withoutPhone = new PassengerProfile(p.passengerId(), p.userAccountId(), p.fullName(),
                    p.dateOfBirth().orElse(null), p.gender().orElse(null), p.preferredLanguage(),
                    p.email().orElse(null), null, p.verificationLevel());
            rows.put(p.userAccountId(), new StoredProfile(withoutPhone,
                    phone == null ? null : phones.encrypt(phone), phone == null ? null : phones.hash(phone)));
        }

        @Override
        public boolean emailUsedByOther(String email, UUID exceptAccountId) {
            return rows.entrySet().stream().anyMatch(e -> !e.getKey().equals(exceptAccountId)
                    && e.getValue().withoutPhone().email().map(email::equalsIgnoreCase).orElse(false));
        }

        @Override
        public boolean phoneUsedByOther(String phoneE164, UUID exceptAccountId) {
            byte[] hash = phones.hash(phoneE164);
            return rows.entrySet().stream().anyMatch(e -> !e.getKey().equals(exceptAccountId)
                    && e.getValue().phoneHash() != null && Arrays.equals(e.getValue().phoneHash(), hash));
        }
    }

    static final class Staff implements StaffStore {
        private final Map<String, Integer> organizations = Map.of(
                "FMC", FMC, "SXD_HN", SXD_HN, "STC_HN", STC_HN, "TRANSERCO", TRANSERCO, "HANOI_METRO", HANOI_METRO);
        private final Map<UUID, StaffProfile> rows = new HashMap<>();

        @Override
        public OptionalInt findOrganizationId(UUID staffId) {
            StaffProfile p = rows.get(staffId);
            return p == null ? OptionalInt.empty() : OptionalInt.of(p.organizationId());
        }

        @Override
        public OptionalInt findOrganizationIdByCode(String organizationCode) {
            Integer id = organizations.get(organizationCode);
            return id == null ? OptionalInt.empty() : OptionalInt.of(id);
        }

        @Override
        public void create(StaffProfile profile, AuditStamp stamp) {
            rows.put(profile.staffId(), profile);
        }

        Optional<StaffProfile> profile(UUID staffId) {
            return Optional.ofNullable(rows.get(staffId));
        }

        void deactivate(UUID staffId) {
            StaffProfile p = rows.get(staffId);
            rows.put(staffId, new StaffProfile(p.staffId(), p.organizationId(), p.staffCode(), p.fullName(), p.email(),
                    p.jobTitle(), false));
        }
    }

    record StoredGrant(UUID accountId, RoleGrant grant, UUID grantedBy) {
    }

    static final class Roles implements RoleStore {
        private final Map<String, RoleDefinition> definitions = new HashMap<>();
        final List<StoredGrant> grants = new ArrayList<>();

        Roles() {
            // PLAN §3 role list and permission matrix (01 §7 + P6).
            add(1, "SYS_ADMIN", RoleScopeType.GLOBAL, DataScope.ALL, "USER_ROLE:ASSIGN");
            add(2, "PASSENGER", RoleScopeType.GLOBAL, DataScope.OWN_RECORDS, "TICKET:PURCHASE", "WALLET:TOPUP", "RIDE:READ_OWN");
            add(3, "OPERATOR_STAFF", RoleScopeType.ORGANIZATION, DataScope.OWN_ORGANIZATION, "TICKET:PURCHASE", "TICKET:SELL_COUNTER", "WALLET:TOPUP");
            add(4, "OPERATOR_ACCOUNTANT", RoleScopeType.ORGANIZATION, DataScope.OWN_ORGANIZATION, "RIDE:READ", "SETTLEMENT:READ", "STATEMENT:CONFIRM");
            add(5, "CLEARING_OPERATOR", RoleScopeType.GLOBAL, DataScope.ALL, "RIDE:READ", "SETTLEMENT:RUN", "SETTLEMENT:READ");
            add(6, "CLEARING_APPROVER", RoleScopeType.GLOBAL, DataScope.ALL, "RIDE:READ", "SETTLEMENT:READ", "SETTLEMENT:APPROVE");
            add(7, "REGULATOR_APPROVER", RoleScopeType.GLOBAL, DataScope.ALL, "RIDE:READ", "SETTLEMENT:READ", "SETTLEMENT:APPROVE", "FAREPOLICY:MANAGE");
            add(8, "FINANCE_VIEWER", RoleScopeType.GLOBAL, DataScope.ALL, "SUBSIDY:READ", "SETTLEMENT:READ");
            add(9, "SUPPORT_AGENT", RoleScopeType.GLOBAL, DataScope.ALL, "RIDE:READ", "ENTITLEMENT:REVIEW", "DISPUTE:RESOLVE");
            add(10, "AUDITOR", RoleScopeType.GLOBAL, DataScope.ALL, "RIDE:READ", "SETTLEMENT:READ", "AUDIT:READ");
        }

        private void add(int id, String code, RoleScopeType scope, DataScope dataScope, String... permissions) {
            definitions.put(code, new RoleDefinition((short) id, code, scope, dataScope, Set.of(permissions)));
        }

        @Override
        public Optional<RoleDefinition> findByCode(String roleCode) {
            return Optional.ofNullable(definitions.get(roleCode));
        }

        @Override
        public List<RoleGrant> findGrants(UUID userAccountId) {
            return grants.stream().filter(g -> g.accountId().equals(userAccountId)).map(StoredGrant::grant).toList();
        }

        @Override
        public void grant(UUID userAccountId, RoleGrant grant, UUID grantedBy, AuditStamp stamp) {
            grants.add(new StoredGrant(userAccountId, grant, grantedBy));
        }

        List<StoredGrant> grantsOf(UUID accountId) {
            return grants.stream().filter(g -> g.accountId().equals(accountId)).toList();
        }
    }

    static final class SentOtps implements OtpSender {
        final List<OtpMessage> messages = new ArrayList<>();

        @Override
        public void send(OtpMessage message) {
            messages.add(message);
        }

        OtpMessage last() {
            return messages.get(messages.size() - 1);
        }
    }

    /** Deterministic codes 100001, 100002, … so every issued code differs. */
    static final class CountingCodes implements OtpCodeGenerator {
        private int next = 100_000;

        @Override
        public String next() {
            next++;
            return Integer.toString(next);
        }
    }

    static final class FixedSession implements CurrentSession {
        private SessionUser user;

        void signIn(SessionUser sessionUser) {
            this.user = sessionUser;
        }

        @Override
        public Optional<SessionUser> user() {
            return Optional.ofNullable(user);
        }
    }
}
