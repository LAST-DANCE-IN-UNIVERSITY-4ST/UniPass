package vn.unipass.clearing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.unipass.clearing.application.IamTestFixture.StoredGrant;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.port.OtpSender.OtpMessage;
import vn.unipass.clearing.application.port.ResetTokenService.ResetToken;
import vn.unipass.clearing.domain.error.ResetTokenInvalid;
import vn.unipass.clearing.application.usecase.SavePassengerProfile.ProfileForm;
import vn.unipass.clearing.domain.error.ContactTaken;
import vn.unipass.clearing.domain.error.InvalidEmail;
import vn.unipass.clearing.domain.error.InvalidPhoneNumber;
import vn.unipass.clearing.domain.error.InvalidProfile;
import vn.unipass.clearing.domain.error.MethodAlreadyLinked;
import vn.unipass.clearing.domain.error.NotAPassenger;
import vn.unipass.clearing.domain.error.ProfileNotFound;
import vn.unipass.clearing.domain.model.Gender;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.VerificationLevel;
import vn.unipass.clearing.application.usecase.SessionUser;
import vn.unipass.clearing.application.usecase.SignInResult;
import vn.unipass.clearing.application.usecase.StaffSeed;
import vn.unipass.clearing.domain.error.AccountDisabled;
import vn.unipass.clearing.domain.error.AccountLocked;
import vn.unipass.clearing.domain.error.AccountPending;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.IdentifierTaken;
import vn.unipass.clearing.domain.error.OtpExpired;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.error.OtpWrong;
import vn.unipass.clearing.domain.error.PermissionDenied;
import vn.unipass.clearing.domain.error.RoleAssignmentRejected;
import vn.unipass.clearing.domain.error.SessionReplaced;
import vn.unipass.clearing.domain.error.WeakPassword;
import vn.unipass.clearing.domain.error.WrongPassword;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.SystemAccount;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** Generated cases of .vibe/UNI-13/TEST.md run against the real use cases with in-memory ports. */
class SignInScenarioTest {

    private static final String APPROVER = "clearing.approver.fmc@unipass.test";
    private static final String PASSWORD = "Password@123";
    private static final String NEW_PASSWORD = "NewPass@2026";
    private static final String WRONG = "WrongPass@1";
    private static final String WRONG_CODE = "000000";

    private IamTestFixture f;

    @BeforeEach
    void setUp() {
        f = new IamTestFixture();
        f.seedPlanStaff();
        f.sent.messages.clear();
    }

    @Test
    @DisplayName("T1 wrong password: WrongPassword with 4 attempts left, no token, no OTP")
    void t1_wrongPasswordLeavesFourAttempts() {
        Throwable failure = catchAuth(() -> f.startSignIn.signIn(APPROVER, WRONG));

        assertThat(failure).isInstanceOf(WrongPassword.class);
        assertThat(((WrongPassword) failure).remainingAttempts()).hasValue(4); // TEST.md T1
        assertThat(f.sent.messages).isEmpty();
    }

    @Test
    @DisplayName("T2 five wrong passwords lock 15 minutes; the correct password right after is refused")
    void t2_fifthWrongPasswordLocksAccount() {
        failPasswordTimes(4);
        f.clock.set(IamTestFixture.T0);

        Throwable fifth = catchAuth(() -> f.startSignIn.signIn(APPROVER, WRONG));
        Throwable correct = catchAuth(() -> f.startSignIn.signIn(APPROVER, PASSWORD));

        Instant expectedUnlock = IamTestFixture.T0.plus(Duration.ofMinutes(15)); // UP-IAM-12
        assertThat(fifth).isInstanceOf(AccountLocked.class);
        assertThat(((AccountLocked) fifth).lockedUntil()).isEqualTo(expectedUnlock);
        assertThat(correct).isInstanceOf(AccountLocked.class);
        assertThat(((AccountLocked) correct).lockedUntil()).isEqualTo(expectedUnlock);
    }

    @Test
    @DisplayName("T3 correct password 16 minutes after the lock: OTP sent, count is 0")
    void t3_correctPasswordAfterLockSignsIn() {
        lockApproverAtT0();
        f.clock.set(IamTestFixture.T0.plus(Duration.ofMinutes(16)));

        SignInResult result = f.startSignIn.signIn(APPROVER, PASSWORD);

        assertThat(result).isInstanceOf(SignInResult.OtpRequired.class);
        assertThat(account(APPROVER).failedLoginCount()).isZero(); // UP-IAM-12
    }

    @Test
    @DisplayName("T4 one wrong password after the lock expired: 4 attempts left, not locked")
    void t4_countRestartsAfterLock() {
        lockApproverAtT0();
        f.clock.set(IamTestFixture.T0.plus(Duration.ofMinutes(16)));

        Throwable failure = catchAuth(() -> f.startSignIn.signIn(APPROVER, WRONG));

        assertThat(failure).isInstanceOf(WrongPassword.class);
        assertThat(((WrongPassword) failure).remainingAttempts()).hasValue(4); // Q-A9
    }

    @Test
    @DisplayName("T5 staff: password sends a 6-digit OTP to their mail, the OTP returns a token with role and organization")
    void t5_staffSignsInWithMailOtp() {
        SignInResult first = f.startSignIn.signIn(APPROVER, PASSWORD);
        OtpMessage mail = f.sent.last();

        AccessToken token = f.completeStaffSignIn.verify(APPROVER, mail.code());

        assertThat(first).isInstanceOf(SignInResult.OtpRequired.class);
        assertThat(f.sent.messages).hasSize(1);
        assertThat(mail.code()).matches("\\d{6}"); // UP-IAM-13
        assertThat(mail.destination()).isEqualTo(APPROVER);
        assertThat(mail.factorType()).isEqualTo(FactorType.EMAIL_OTP);
        Jwt jwt = f.decode(token.value());
        assertThat(jwt.getSubject()).isEqualTo(account(APPROVER).id().toString());
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CLEARING_APPROVER");
        assertThat(((Number) jwt.getClaim("org")).intValue()).isEqualTo(IamTestFixture.FMC);
    }

    @Test
    @DisplayName("T6 passenger: correct password returns a token at once, no OTP")
    void t6_passengerSignsInWithoutOtp() {
        f.activePassenger(RegistrationMethod.PHONE, "0912345678", PASSWORD);
        f.sent.messages.clear();

        SignInResult result = f.startSignIn.signIn("+84912345678", PASSWORD);

        assertThat(result).isInstanceOf(SignInResult.SignedIn.class);
        assertThat(f.sent.messages).isEmpty(); // N4
    }

    @Test
    @DisplayName("T7 locked account resets the password with the OTP: unlocked, signs in with the new password")
    void t7_resetUnlocksAccount() {
        lockApproverAtT0();
        f.requestPasswordReset.request(APPROVER);
        f.clock.set(IamTestFixture.T0.plus(Duration.ofMinutes(1)));

        String token = f.verifyPasswordReset.verify(APPROVER, f.sent.last().code()).value();
        f.resetPassword.reset(token, NEW_PASSWORD);
        SignInResult result = f.startSignIn.signIn(APPROVER, NEW_PASSWORD);

        assertThat(account(APPROVER).lockedUntil()).isEmpty();
        assertThat(account(APPROVER).failedLoginCount()).isZero();
        assertThat(result).isInstanceOf(SignInResult.OtpRequired.class);
    }

    @Test
    @DisplayName("T8 correct reset code after 3 minutes 1 second is refused; password unchanged")
    void t8_expiredResetCodeIsRefused() {
        f.requestPasswordReset.request(APPROVER);
        String code = f.sent.last().code();
        f.clock.advance(Duration.ofMinutes(3).plusSeconds(1));

        Throwable failure = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, code));

        assertThat(failure).isInstanceOf(OtpExpired.class); // UP-IAM-13
        assertThat(f.startSignIn.signIn(APPROVER, PASSWORD)).isInstanceOf(SignInResult.OtpRequired.class);
    }

    @Test
    @DisplayName("T9 five wrong reset codes cancel the code; the correct code afterwards is refused")
    void t9_fiveWrongCodesCancelTheCode() {
        f.requestPasswordReset.request(APPROVER);
        String code = f.sent.last().code();

        List<Integer> remaining = List.of(
                remainingAfterWrongReset(), remainingAfterWrongReset(), remainingAfterWrongReset(),
                remainingAfterWrongReset(), remainingAfterWrongReset());
        Throwable correct = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, code));

        assertThat(remaining).containsExactly(4, 3, 2, 1, 0); // TEST.md T9
        assertThat(correct).isInstanceOf(OtpNotPending.class);
    }

    @Test
    @DisplayName("T10 reusing a code after a successful reset is refused")
    void t10_resetCodeIsSingleUse() {
        f.requestPasswordReset.request(APPROVER);
        String code = f.sent.last().code();
        f.resetPassword.reset(f.verifyPasswordReset.verify(APPROVER, code).value(), NEW_PASSWORD);

        Throwable again = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, code));

        assertThat(again).isInstanceOf(OtpNotPending.class); // UP-IAM-13
    }

    @Test
    @DisplayName("T15 seeding on empty stores: 11 ACTIVE staff with staff row, verified mail factor and role; all can sign in")
    void t15_seedCreatesElevenUsableStaffAccounts() {
        List<String> identifiers = IamTestFixture.PLAN_SEEDS.stream().map(StaffSeed::email).toList();

        List<SignInResult> results = identifiers.stream().map(id -> f.startSignIn.signIn(id, PASSWORD)).toList();

        assertThat(f.accounts.count()).isEqualTo(11); // PLAN §4
        assertThat(results).allMatch(r -> r instanceof SignInResult.OtpRequired);
        assertThat(IamTestFixture.PLAN_SEEDS).allSatisfy(seed -> {
            UserAccount a = account(seed.email());
            assertThat(a.userType()).isEqualTo(UserType.STAFF);
            assertThat(a.status()).isEqualTo(AccountStatus.ACTIVE);
            assertThat(f.staff.profile(a.id())).isPresent();
            assertThat(f.factors.find(a.id(), FactorType.EMAIL_OTP)).get().extracting(MfaFactor::verified).isEqualTo(true);
            assertThat(f.roles.findGrants(a.id())).extracting(g -> g.role().code()).containsExactly(seed.roleCode());
        });
        RoleGrant transercoAccountant = f.roles.findGrants(account("accountant.transerco@unipass.test").id()).get(0);
        assertThat(transercoAccountant.organizationId()).contains(IamTestFixture.TRANSERCO);
        RoleGrant metroStaff = f.roles.findGrants(account("staff.metro@unipass.test").id()).get(0);
        assertThat(metroStaff.organizationId()).contains(IamTestFixture.HANOI_METRO);
    }

    @Test
    @DisplayName("T16 seeded PasswordHash is a BCrypt string, not the raw password")
    void t16_seededPasswordIsBcrypt() {
        List<String> hashes = IamTestFixture.PLAN_SEEDS.stream()
                .map(s -> account(s.email()).passwordHash().orElseThrow())
                .toList();

        assertThat(hashes).allSatisfy(h -> {
            assertThat(h).startsWith("$2"); // UP-IAM-02
            assertThat(h).isNotEqualTo(PASSWORD);
        });
    }

    @Test
    @DisplayName("T17 running the seed again keeps 11 accounts and does not overwrite a changed password")
    void t17_seedAgainKeepsChangedPassword() {
        f.resetPassword.reset(f.resetToken(APPROVER), NEW_PASSWORD);

        f.seedPlanStaff();

        assertThat(f.accounts.count()).isEqualTo(11);
        assertThat(f.startSignIn.signIn(APPROVER, NEW_PASSWORD)).isInstanceOf(SignInResult.OtpRequired.class);
        assertThat(catchAuth(() -> f.startSignIn.signIn(APPROVER, PASSWORD))).isInstanceOf(WrongPassword.class);
    }

    @Test
    @DisplayName("T19 Transerco accountant given OPERATOR_ACCOUNTANT of Metro is refused; no role row")
    void t19_organizationRoleOfAnotherOrganizationIsRefused() {
        StaffSeed wrongOrg = new StaffSeed("ketoan.lech@unipass.test", "X-1", "Kế toán", "Kế toán", "TRANSERCO",
                "OPERATOR_ACCOUNTANT", "HANOI_METRO");

        Throwable failure = catchAuth(() -> f.seedStaffAccounts.seed(List.of(wrongOrg), PASSWORD));

        assertThat(failure).isInstanceOf(RoleAssignmentRejected.class); // UP-IAM-05
        assertThat(f.accounts.byIdentifier("ketoan.lech@unipass.test")).isEmpty();
    }

    @Test
    @DisplayName("T20 adding CLEARING_APPROVER to a CLEARING_OPERATOR holder is refused")
    void t20_approverOnOperatorIsRefused() {
        StaffSeed asApprover = new StaffSeed("clearing.operator.fmc@unipass.test", "FMC-CLEARING-OPERATOR", "Người lập",
                "Lập", "FMC", "CLEARING_APPROVER");

        Throwable failure = catchAuth(() -> f.seedStaffAccounts.seed(List.of(asApprover), PASSWORD));

        assertThat(failure).isInstanceOf(RoleAssignmentRejected.class); // UP-IAM-08
        assertThat(f.roles.findGrants(account("clearing.operator.fmc@unipass.test").id()))
                .extracting(g -> g.role().code()).containsExactly("CLEARING_OPERATOR");
    }

    @Test
    @DisplayName("T21 adding CLEARING_OPERATOR to a CLEARING_APPROVER holder is refused")
    void t21_operatorOnApproverIsRefused() {
        StaffSeed asOperator = new StaffSeed(APPROVER, "FMC-CLEARING-APPROVER", "Người duyệt 1", "Duyệt", "FMC",
                "CLEARING_OPERATOR");

        Throwable failure = catchAuth(() -> f.seedStaffAccounts.seed(List.of(asOperator), PASSWORD));

        assertThat(failure).isInstanceOf(RoleAssignmentRejected.class); // UP-IAM-08
    }

    @Test
    @DisplayName("T23 registered but not verified: sign-in refused, account stays PENDING")
    void t23_pendingPassengerCannotSignIn() {
        f.registerPassenger.register(RegistrationMethod.PHONE, "0912345678", PASSWORD);

        Throwable failure = catchAuth(() -> f.startSignIn.signIn("+84912345678", PASSWORD));

        assertThat(failure).isInstanceOf(AccountPending.class); // UP-IAM-18
        assertThat(account("+84912345678").status()).isEqualTo(AccountStatus.PENDING);
    }

    @Test
    @DisplayName("T24 approver whose role ended 1 second ago has no SETTLEMENT:APPROVE")
    void t24_endedRoleIsNotCounted() {
        Jwt jwt = f.decode(signInStaff(APPROVER).value());
        UUID approver = account(APPROVER).id();
        RoleGrant current = f.roles.findGrants(approver).get(0);
        f.roles.grants.removeIf(g -> g.accountId().equals(approver));
        f.roles.grants.add(new StoredGrant(approver, new RoleGrant(current.role(), null,
                IamTestFixture.T0.minus(Duration.ofDays(1)), IamTestFixture.T0.minusSeconds(1)), SystemAccount.ID));
        f.clock.set(IamTestFixture.T0);
        f.session.signIn(f.authenticateSession.authenticate(approver, loginAt(jwt)));

        boolean allowed = f.authZ.hasPermission("SETTLEMENT:APPROVE");

        assertThat(allowed).isFalse(); // UP-IAM-09
    }

    @Test
    @DisplayName("T25 OPERATOR_STAFF asking for SETTLEMENT:APPROVE gets PermissionDenied")
    void t25_missingPermissionIsDenied() {
        signInSession("staff.transerco@unipass.test");

        Throwable failure = catchAuth(() -> f.authZ.requirePermission("SETTLEMENT:APPROVE"));

        assertThat(failure).isInstanceOf(PermissionDenied.class); // UP-IAM-04
    }

    @Test
    @DisplayName("T26 Transerco accountant: organization scope is Transerco")
    void t26_ownOrganizationScope() {
        signInSession("accountant.transerco@unipass.test");

        OptionalInt scope = f.authZ.organizationScope("SETTLEMENT:READ");

        assertThat(scope).hasValue(IamTestFixture.TRANSERCO); // UP-IAM-05, Q34
    }

    @Test
    @DisplayName("T27 signing in again on another device replaces the first session")
    void t27_secondSignInReplacesFirstSession() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.PHONE, "0912345678", PASSWORD);
        f.clock.set(IamTestFixture.T0);
        AccessToken a = signedIn(f.startSignIn.signIn("+84912345678", PASSWORD));
        f.clock.set(IamTestFixture.T0.plus(Duration.ofMinutes(1)));
        AccessToken b = signedIn(f.startSignIn.signIn("+84912345678", PASSWORD));

        Throwable first = catchAuth(() -> f.authenticateSession.authenticate(passenger.id(), loginAt(f.decode(a.value()))));
        SessionUser second = f.authenticateSession.authenticate(passenger.id(), loginAt(f.decode(b.value())));

        assertThat(first).isInstanceOf(SessionReplaced.class); // Q-A20, P19
        assertThat(second.accountId()).isEqualTo(passenger.id());
    }

    @Test
    @DisplayName("T28 weak passwords are refused at registration and at reset")
    void t28_weakPasswordsAreRefused() {
        String hashBefore = account(APPROVER).passwordHash().orElseThrow();
        String token = f.resetToken(APPROVER);

        Throwable atRegister = catchAuth(() -> f.registerPassenger.register(RegistrationMethod.PHONE, "0912345678", "Password123"));
        Throwable atReset = catchAuth(() -> f.resetPassword.reset(token, "Pass@1a"));

        assertThat(atRegister).isInstanceOf(WeakPassword.class); // N2
        assertThat(atReset).isInstanceOf(WeakPassword.class);
        assertThat(f.accounts.byIdentifier("+84912345678")).isEmpty();
        assertThat(account(APPROVER).passwordHash()).contains(hashBefore);
    }

    @Test
    @DisplayName("T29 a second reset request 59 seconds later is answered silently; one code sent")
    void t29_resendWithinSixtySecondsIsSilent() {
        f.requestPasswordReset.request(APPROVER);
        f.clock.advance(Duration.ofSeconds(59));

        assertThatCode(() -> f.requestPasswordReset.request(APPROVER)).doesNotThrowAnyException(); // B45, Q-A53

        assertThat(f.sent.messages).hasSize(1); // P10
    }

    @Test
    @DisplayName("T94 a repeat within 60 s and an unknown identifier answer alike; the first code still works")
    void t94_repeatKeepsTheFirstCode() {
        f.requestPasswordReset.request(APPROVER);
        String first = f.sent.last().code();
        f.clock.advance(Duration.ofSeconds(30));

        assertThatCode(() -> f.requestPasswordReset.request(APPROVER)).doesNotThrowAnyException();
        assertThatCode(() -> f.requestPasswordReset.request("khongco@unipass.test")).doesNotThrowAnyException();
        f.clock.advance(Duration.ofSeconds(10));
        ResetToken token = f.verifyPasswordReset.verify(APPROVER, first);

        assertThat(f.sent.messages).extracting(OtpMessage::code).containsExactly(first); // Q-A54
        assertThat(token.value()).isNotBlank();
    }

    @Test
    @DisplayName("T30 reset request for an unknown identifier: no error, no code sent")
    void t30_unknownIdentifierIsSilent() {
        assertThatCode(() -> f.requestPasswordReset.request("khongco@unipass.test")).doesNotThrowAnyException();

        assertThat(f.sent.messages).isEmpty(); // P10
    }

    @Test
    @DisplayName("T32 SYSTEM cannot sign in")
    void t32_systemAccountIsDisabled() {
        f.accounts.save(new UserAccount(SystemAccount.ID, UserType.SERVICE, "system", null, AccountStatus.DISABLED, 0,
                null, null, null, false), new AuditStamp(SystemAccount.ID, IamTestFixture.T0));

        Throwable failure = catchAuth(() -> f.startSignIn.signIn("system", PASSWORD));

        assertThat(failure).isInstanceOf(AccountDisabled.class); // P5
    }

    @Test
    @DisplayName("T33 a LOGIN code cannot reset the password")
    void t33_loginCodeCannotResetPassword() {
        f.startSignIn.signIn(APPROVER, PASSWORD);
        OtpMessage login = f.sent.last();

        Throwable failure = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, login.code()));

        assertThat(login.purpose()).isEqualTo(OtpPurpose.LOGIN);
        assertThat(failure).isInstanceOfAny(OtpWrong.class, OtpNotPending.class); // P9
        assertThat(catchAuth(() -> f.startSignIn.signIn(APPROVER, NEW_PASSWORD))).isInstanceOf(WrongPassword.class);
    }

    @Test
    @DisplayName("T34 staff with tblStaff.IsActive = false can still sign in")
    void t34_inactiveStaffRowDoesNotBlockSignIn() {
        f.staff.deactivate(account(APPROVER).id());

        SignInResult result = f.startSignIn.signIn(APPROVER, PASSWORD);

        assertThat(result).isInstanceOf(SignInResult.OtpRequired.class); // N5
    }

    // ----- sign-up in 6 steps, profile, linking (SPECS §4.9, §4.10) -----

    private static final String PHONE = "0912345678";
    private static final String PHONE_E164 = "+84912345678";
    private static final String EMAIL = "khach@example.com";
    private static final LocalDate BIRTH = LocalDate.parse("2000-01-15");

    @Test
    @DisplayName("T61 register by EMAIL: PENDING, lower-case identifier, one EMAIL_OTP factor, REGISTER code by mail")
    void t61_registerByEmail() {
        f.registerPassenger.register(RegistrationMethod.EMAIL, "Khach@Example.com", PASSWORD);

        UserAccount passenger = account(EMAIL);
        assertThat(passenger.loginIdentifier()).isEqualTo(EMAIL); // Q-A39
        assertThat(passenger.status()).isEqualTo(AccountStatus.PENDING);
        assertThat(f.factors.find(passenger.id(), FactorType.EMAIL_OTP)).get()
                .extracting(fa -> fa.destination().orElseThrow()).isEqualTo(EMAIL);
        assertThat(f.factors.find(passenger.id(), FactorType.SMS_OTP)).isEmpty();
        assertThat(f.sent.messages).singleElement().satisfies(m -> {
            assertThat(m.factorType()).isEqualTo(FactorType.EMAIL_OTP);
            assertThat(m.purpose()).isEqualTo(OtpPurpose.REGISTER);
        });
    }

    @Test
    @DisplayName("T62 register by PHONE: E.164 identifier, one SMS_OTP factor, code by SMS")
    void t62_registerByPhone() {
        f.registerPassenger.register(RegistrationMethod.PHONE, PHONE, PASSWORD);

        UserAccount passenger = account(PHONE_E164);
        assertThat(passenger.loginIdentifier()).isEqualTo(PHONE_E164); // Q-A39
        assertThat(f.factors.find(passenger.id(), FactorType.SMS_OTP)).isPresent();
        assertThat(f.factors.find(passenger.id(), FactorType.EMAIL_OTP)).isEmpty();
        assertThat(f.sent.messages).singleElement().satisfies(m -> {
            assertThat(m.factorType()).isEqualTo(FactorType.SMS_OTP);
            assertThat(m.destination()).isEqualTo(PHONE_E164);
        });
    }

    @Test
    @DisplayName("T63 verify: token for the account, ACTIVE, PASSENGER by SYSTEM, SMS factor verified, no profile yet")
    void t63_verifyActivatesAndSignsIn() {
        f.registerPassenger.register(RegistrationMethod.PHONE, PHONE, PASSWORD);

        AccessToken token = f.verifyPassengerRegistration.verify(RegistrationMethod.PHONE, PHONE, f.sent.last().code());

        UserAccount passenger = account(PHONE_E164);
        Jwt jwt = f.decode(token.value());
        assertThat(jwt.getSubject()).isEqualTo(passenger.id().toString()); // Q-A44
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("PASSENGER");
        assertThat(passenger.status()).isEqualTo(AccountStatus.ACTIVE);
        List<StoredGrant> grants = f.roles.grantsOf(passenger.id());
        assertThat(grants).extracting(g -> g.grant().role().code()).containsExactly("PASSENGER");
        assertThat(grants.get(0).grantedBy()).isEqualTo(SystemAccount.ID);
        assertThat(f.factors.find(passenger.id(), FactorType.SMS_OTP)).get().extracting(MfaFactor::verified)
                .isEqualTo(true);
        assertThat(f.profiles.rows).doesNotContainKey(passenger.id());
    }

    @Test
    @DisplayName("T64 verified without a profile: sign-in still works")
    void t64_signInWithoutProfile() {
        f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);

        SignInResult result = f.startSignIn.signIn(PHONE_E164, PASSWORD);

        assertThat(result).isInstanceOf(SignInResult.SignedIn.class); // Q-A44
    }

    @Test
    @DisplayName("T65 first profile save for a phone sign-up: PHONE_OTP, ACTIVE row, vi, phone encrypted and hashed")
    void t65_firstProfileForPhoneSignUp() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);

        f.saveProfile.save(passenger.id(), new ProfileForm("Nguyễn Văn A", BIRTH, null, null));

        PassengerProfile profile = f.getProfile.get(passenger.id());
        assertThat(profile.userAccountId()).isEqualTo(passenger.id());
        assertThat(profile.fullName()).isEqualTo("Nguyễn Văn A"); // Q-A41
        assertThat(profile.dateOfBirth()).contains(BIRTH);
        assertThat(profile.verificationLevel()).isEqualTo(VerificationLevel.PHONE_OTP); // Q-A37
        assertThat(profile.preferredLanguage()).isEqualTo("vi");
        assertThat(profile.email()).isEmpty();
        IamTestFixture.StoredProfile row = f.profiles.rows.get(passenger.id());
        assertThat(f.phoneCrypto.decrypt(row.phoneEnc())).isEqualTo(PHONE_E164); // Q-A35
        assertThat(row.phoneHash()).isEqualTo(f.phoneCrypto.hash(PHONE_E164));
    }

    @Test
    @DisplayName("T66 first profile save for an email sign-up: NONE, email set, no phone")
    void t66_firstProfileForEmailSignUp() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);

        f.saveProfile.save(passenger.id(), new ProfileForm("Trần Thị B", BIRTH, null, null));

        PassengerProfile profile = f.getProfile.get(passenger.id());
        assertThat(profile.verificationLevel()).isEqualTo(VerificationLevel.NONE); // Q-A37
        assertThat(profile.email()).contains(EMAIL);
        assertThat(f.profiles.rows.get(passenger.id()).phoneEnc()).isNull();
        assertThat(f.profiles.rows.get(passenger.id()).phoneHash()).isNull();
    }

    @Test
    @DisplayName("T67 later save updates the same profile and keeps the level")
    void t67_profileUpdateKeepsLevel() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);
        PassengerProfile first = f.saveProfile.save(passenger.id(), new ProfileForm("Nguyễn Văn A", BIRTH, null, null));

        f.saveProfile.save(passenger.id(), new ProfileForm("Nguyễn Văn B", BIRTH, "MALE", null));

        PassengerProfile profile = f.getProfile.get(passenger.id());
        assertThat(profile.passengerId()).isEqualTo(first.passengerId()); // Q-A44
        assertThat(profile.fullName()).isEqualTo("Nguyễn Văn B");
        assertThat(profile.gender()).contains(Gender.MALE);
        assertThat(profile.verificationLevel()).isEqualTo(VerificationLevel.PHONE_OTP);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "no-full-name, '', 2000-01-15, , ",
        "birth-tomorrow, Nguyễn Văn A, 2026-10-21, , ",
        "gender-x, Nguyễn Văn A, 2000-01-15, X, ",
        "language-fr, Nguyễn Văn A, 2000-01-15, , fr"
    })
    @DisplayName("T68 a first save that breaks a rule is refused and creates nothing")
    void t68_invalidProfileIsRefused(String partition, String name, LocalDate birth, String gender, String language) {
        UserAccount passenger = f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);

        Throwable failure = catchAuth(() -> f.saveProfile.save(passenger.id(), new ProfileForm(name, birth, gender, language)));

        assertThat(failure).isInstanceOf(InvalidProfile.class); // Q-A41
        assertThat(f.profiles.rows).doesNotContainKey(passenger.id());
    }

    @Test
    @DisplayName("T69 registering an active phone again is refused")
    void t69_activeIdentifierIsTaken() {
        f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);

        Throwable failure = catchAuth(() -> f.registerPassenger.register(RegistrationMethod.PHONE, PHONE, PASSWORD));

        assertThat(failure).isInstanceOf(IdentifierTaken.class); // Q-A39, Q-A45
    }

    @Test
    @DisplayName("T70 a PENDING phone registers again after 61 s: old code fails, new code works")
    void t70_pendingRegistersAgain() {
        f.registerPassenger.register(RegistrationMethod.PHONE, PHONE, PASSWORD);
        String m1 = f.sent.last().code();
        f.clock.advance(Duration.ofSeconds(61));
        f.registerPassenger.register(RegistrationMethod.PHONE, PHONE, PASSWORD);
        String m2 = f.sent.last().code();

        Throwable withM1 = catchAuth(() -> f.verifyPassengerRegistration.verify(RegistrationMethod.PHONE, PHONE, m1));
        f.verifyPassengerRegistration.verify(RegistrationMethod.PHONE, PHONE, m2);

        assertThat(withM1).isInstanceOf(OtpWrong.class); // Q-A44
        assertThat(account(PHONE_E164).status()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("T71 an address of the wrong kind for the method is refused")
    void t71_addressMustMatchMethod() {
        Throwable phoneAsEmail = catchAuth(() -> f.registerPassenger.register(RegistrationMethod.EMAIL, PHONE, PASSWORD));
        Throwable emailAsPhone = catchAuth(() -> f.registerPassenger.register(RegistrationMethod.PHONE, EMAIL, PASSWORD));

        assertThat(phoneAsEmail).isInstanceOf(InvalidEmail.class); // Q-A39
        assertThat(emailAsPhone).isInstanceOf(InvalidPhoneNumber.class);
    }

    @Test
    @DisplayName("T72 phone sign-up forgets the password: SMS code, reset, sign in with the new password")
    void t72_resetByPhoneUsesSms() {
        f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);
        f.clock.advance(Duration.ofMinutes(2));

        f.requestPasswordReset.request(PHONE_E164);
        OtpMessage sms = f.sent.last();
        f.resetPassword.reset(f.verifyPasswordReset.verify(PHONE_E164, sms.code()).value(), NEW_PASSWORD);

        assertThat(sms.factorType()).isEqualTo(FactorType.SMS_OTP); // Q-A43
        assertThat(sms.purpose()).isEqualTo(OtpPurpose.PASSWORD_RESET);
        assertThat(f.startSignIn.signIn(PHONE_E164, NEW_PASSWORD)).isInstanceOf(SignInResult.SignedIn.class);
    }

    @Test
    @DisplayName("T73 email sign-up forgets the password: mail code to the email")
    void t73_resetByEmailUsesMail() {
        f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.clock.advance(Duration.ofMinutes(2));

        f.requestPasswordReset.request(EMAIL);

        assertThat(f.sent.last().factorType()).isEqualTo(FactorType.EMAIL_OTP); // Q-A43
        assertThat(f.sent.last().purpose()).isEqualTo(OtpPurpose.PASSWORD_RESET);
        assertThat(f.sent.last().destination()).isEqualTo(EMAIL);
    }

    @Test
    @DisplayName("T74 staff forgets the password: mail code")
    void t74_staffResetUsesMail() {
        f.requestPasswordReset.request(APPROVER);

        assertThat(f.sent.last().factorType()).isEqualTo(FactorType.EMAIL_OTP); // Q-A43
        assertThat(f.sent.last().destination()).isEqualTo(APPROVER);
    }

    @Test
    @DisplayName("T75 staff cannot use the passenger profile; a passenger without profile gets not-found")
    void t75_profileIsForPassengersOnly() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);

        Throwable staff = catchAuth(() -> f.getProfile.get(account(APPROVER).id()));
        Throwable missing = catchAuth(() -> f.getProfile.get(passenger.id()));

        assertThat(staff).isInstanceOf(NotAPassenger.class); // Q-A44
        assertThat(missing).isInstanceOf(ProfileNotFound.class);
    }

    @Test
    @DisplayName("T77 email sign-up links a phone: SMS code LINK_CONTACT to the new phone, factor not yet verified")
    void t77_startLinkingPhone() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.sent.messages.clear();

        f.startContactLink.start(passenger.id(), RegistrationMethod.PHONE, "0987654321");

        assertThat(f.sent.messages).singleElement().satisfies(m -> {
            assertThat(m.factorType()).isEqualTo(FactorType.SMS_OTP); // Q-A47
            assertThat(m.destination()).isEqualTo("+84987654321");
            assertThat(m.purpose()).isEqualTo(OtpPurpose.LINK_CONTACT);
        });
        assertThat(f.factors.find(passenger.id(), FactorType.SMS_OTP)).get().extracting(MfaFactor::verified)
                .isEqualTo(false);
    }

    @Test
    @DisplayName("T78 after linking, the passenger signs in with the phone and with the email")
    void t78_signInWithLinkedPhone() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.startContactLink.start(passenger.id(), RegistrationMethod.PHONE, "0987654321");

        f.verifyContactLink.verify(passenger.id(), RegistrationMethod.PHONE, f.sent.last().code());

        assertThat(f.factors.find(passenger.id(), FactorType.SMS_OTP)).get().extracting(MfaFactor::verified)
                .isEqualTo(true);
        Jwt byPhone = f.decode(signedIn(f.startSignIn.signIn("0987654321", PASSWORD)).value()); // Q-A46
        Jwt byEmail = f.decode(signedIn(f.startSignIn.signIn(EMAIL, PASSWORD)).value());
        assertThat(byPhone.getSubject()).isEqualTo(passenger.id().toString());
        assertThat(byEmail.getSubject()).isEqualTo(passenger.id().toString());
    }

    @Test
    @DisplayName("T79 linking a phone to a profile with NONE stores the phone and raises the level to PHONE_OTP")
    void t79_linkedPhoneRaisesLevel() {
        UserAccount passenger = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.saveProfile.save(passenger.id(), new ProfileForm("Trần Thị B", BIRTH, null, null));
        f.startContactLink.start(passenger.id(), RegistrationMethod.PHONE, "0987654321");

        f.verifyContactLink.verify(passenger.id(), RegistrationMethod.PHONE, f.sent.last().code());

        IamTestFixture.StoredProfile row = f.profiles.rows.get(passenger.id());
        assertThat(f.phoneCrypto.decrypt(row.phoneEnc())).isEqualTo("+84987654321"); // Q-A47
        assertThat(row.phoneHash()).isEqualTo(f.phoneCrypto.hash("+84987654321"));
        assertThat(f.getProfile.get(passenger.id()).verificationLevel()).isEqualTo(VerificationLevel.PHONE_OTP); // Q-A37
    }

    @Test
    @DisplayName("T80 linking a phone that is another account's identifier is refused; no code sent")
    void t80_linkingTakenPhoneIsRefused() {
        f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);
        UserAccount b = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.sent.messages.clear();

        Throwable failure = catchAuth(() -> f.startContactLink.start(b.id(), RegistrationMethod.PHONE, PHONE));

        assertThat(failure).isInstanceOf(ContactTaken.class); // Q-A45
        assertThat(f.sent.messages).isEmpty();
    }

    @Test
    @DisplayName("T81 linking a method the account already has is refused")
    void t81_secondLinkOfSameKindIsRefused() {
        UserAccount byPhone = f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);
        UserAccount byEmail = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.startContactLink.start(byPhone.id(), RegistrationMethod.EMAIL, "lienket@example.com");
        f.verifyContactLink.verify(byPhone.id(), RegistrationMethod.EMAIL, f.sent.last().code());

        Throwable samePhone = catchAuth(() -> f.startContactLink.start(byPhone.id(), RegistrationMethod.PHONE, "0987654321"));
        Throwable secondEmail = catchAuth(() -> f.startContactLink.start(byPhone.id(), RegistrationMethod.EMAIL, "khac@example.com"));
        Throwable sameEmail = catchAuth(() -> f.startContactLink.start(byEmail.id(), RegistrationMethod.EMAIL, "khac@example.com"));

        assertThat(samePhone).isInstanceOf(MethodAlreadyLinked.class); // Q-A47, Q-A48
        assertThat(secondEmail).isInstanceOf(MethodAlreadyLinked.class);
        assertThat(sameEmail).isInstanceOf(MethodAlreadyLinked.class);
    }

    @Test
    @DisplayName("T82 a phone linked to one account cannot register another")
    void t82_linkedPhoneCannotRegister() {
        UserAccount b = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.startContactLink.start(b.id(), RegistrationMethod.PHONE, "0987654321");
        f.verifyContactLink.verify(b.id(), RegistrationMethod.PHONE, f.sent.last().code());

        Throwable failure = catchAuth(() -> f.registerPassenger.register(RegistrationMethod.PHONE, "0987654321", PASSWORD));

        assertThat(failure).isInstanceOf(IdentifierTaken.class); // Q-A45
    }

    @Test
    @DisplayName("T83 forgot password by the linked phone: SMS code; sign in by email with the new password")
    void t83_resetByLinkedPhone() {
        UserAccount b = f.activePassenger(RegistrationMethod.EMAIL, EMAIL, PASSWORD);
        f.startContactLink.start(b.id(), RegistrationMethod.PHONE, "0987654321");
        f.verifyContactLink.verify(b.id(), RegistrationMethod.PHONE, f.sent.last().code());
        f.clock.advance(Duration.ofMinutes(2));

        f.requestPasswordReset.request("0987654321");
        OtpMessage sms = f.sent.last();
        f.resetPassword.reset(f.verifyPasswordReset.verify("0987654321", sms.code()).value(), NEW_PASSWORD);

        assertThat(sms.factorType()).isEqualTo(FactorType.SMS_OTP); // Q-A50
        assertThat(sms.destination()).isEqualTo("+84987654321");
        assertThat(sms.purpose()).isEqualTo(OtpPurpose.PASSWORD_RESET);
        assertThat(f.startSignIn.signIn(EMAIL, NEW_PASSWORD)).isInstanceOf(SignInResult.SignedIn.class);
    }

    @Test
    @DisplayName("T86 correct reset code returns a PASSWORD_RESET token for the account; password unchanged; the code works once")
    void t86_verifyReturnsResetTokenOnly() {
        f.requestPasswordReset.request(APPROVER);
        String code = f.sent.last().code();

        ResetToken token = f.verifyPasswordReset.verify(APPROVER, code);
        Throwable again = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, code));
        f.clock.advance(Duration.ofSeconds(61));

        Jwt jwt = f.decode(token.value());
        assertThat(jwt.getSubject()).isEqualTo(account(APPROVER).id().toString()); // B44
        assertThat(jwt.getClaimAsString("purpose")).isEqualTo("PASSWORD_RESET");
        assertThat(again).isInstanceOf(OtpNotPending.class); // B42
        assertThat(f.startSignIn.signIn(APPROVER, PASSWORD)).isInstanceOf(SignInResult.OtpRequired.class);
    }

    @Test
    @DisplayName("T87 five wrong codes at the verify step: 4, 3, 2, 1, 0 left; the correct code afterwards is refused")
    void t87_fiveWrongCodesAtVerify() {
        f.requestPasswordReset.request(APPROVER);
        String code = f.sent.last().code();

        List<Integer> remaining = List.of(
                remainingAfterWrongReset(), remainingAfterWrongReset(), remainingAfterWrongReset(),
                remainingAfterWrongReset(), remainingAfterWrongReset());
        Throwable correct = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, code));

        assertThat(remaining).containsExactly(4, 3, 2, 1, 0); // B42, UP-IAM-13
        assertThat(correct).isInstanceOf(OtpNotPending.class);
    }

    @Test
    @DisplayName("T88 locked account: request, verify, confirm; unlocked, count 0, signs in with the new password")
    void t88_confirmUnlocksAccount() {
        lockApproverAtT0();
        f.clock.set(IamTestFixture.T0.plus(Duration.ofMinutes(1)));

        f.resetPassword.reset(f.resetToken(APPROVER), NEW_PASSWORD);
        f.clock.advance(Duration.ofSeconds(61));

        assertThat(account(APPROVER).lockedUntil()).isEmpty(); // B43
        assertThat(account(APPROVER).failedLoginCount()).isZero();
        assertThat(f.startSignIn.signIn(APPROVER, NEW_PASSWORD)).isInstanceOf(SignInResult.OtpRequired.class);
    }

    @Test
    @DisplayName("T89 the same reset token a second time is refused; the password stays the first new one")
    void t89_resetTokenIsSingleUse() {
        f.clock.advance(Duration.ofMinutes(1));
        String token = f.resetToken(APPROVER);
        f.resetPassword.reset(token, NEW_PASSWORD);
        f.clock.advance(Duration.ofMinutes(1));

        Throwable again = catchAuth(() -> f.resetPassword.reset(token, "Another@2026"));

        assertThat(again).isInstanceOf(ResetTokenInvalid.class); // B44
        assertThat(f.startSignIn.signIn(APPROVER, NEW_PASSWORD)).isInstanceOf(SignInResult.OtpRequired.class);
    }

    @Test
    @DisplayName("T90 reset token used 10 minutes 1 second after it was issued is refused")
    void t90_expiredResetTokenIsRefused() {
        String token = f.resetToken(APPROVER);
        f.clock.advance(Duration.ofMinutes(10).plusSeconds(1));

        Throwable failure = catchAuth(() -> f.resetPassword.reset(token, NEW_PASSWORD));

        assertThat(failure).isInstanceOf(ResetTokenInvalid.class); // B44, Q-A51
        assertThat(catchAuth(() -> f.startSignIn.signIn(APPROVER, NEW_PASSWORD))).isInstanceOf(WrongPassword.class);
    }

    @Test
    @DisplayName("T91 a weak new password keeps the reset token usable for a strong one")
    void t91_weakPasswordKeepsToken() {
        String token = f.resetToken(APPROVER);
        f.clock.advance(Duration.ofMinutes(1));

        Throwable weak = catchAuth(() -> f.resetPassword.reset(token, "Pass@1a"));
        f.resetPassword.reset(token, NEW_PASSWORD);
        f.clock.advance(Duration.ofSeconds(61));

        assertThat(weak).isInstanceOf(WeakPassword.class); // Q-A52
        assertThat(f.startSignIn.signIn(APPROVER, NEW_PASSWORD)).isInstanceOf(SignInResult.OtpRequired.class);
    }

    @Test
    @DisplayName("T92 a passenger access token cannot be used as a reset token")
    void t92_accessTokenIsNotAResetToken() {
        f.activePassenger(RegistrationMethod.PHONE, PHONE, PASSWORD);
        AccessToken access = signedIn(f.startSignIn.signIn(PHONE_E164, PASSWORD));

        Throwable failure = catchAuth(() -> f.resetPassword.reset(access.value(), NEW_PASSWORD));

        assertThat(failure).isInstanceOf(ResetTokenInvalid.class); // B44
        assertThat(f.startSignIn.signIn(PHONE_E164, PASSWORD)).isInstanceOf(SignInResult.SignedIn.class);
    }

    // ----- helpers -----

    private UserAccount account(String identifier) {
        return f.accounts.byIdentifier(identifier).orElseThrow();
    }

    private void failPasswordTimes(int times) {
        for (int i = 0; i < times; i++) {
            catchAuth(() -> f.startSignIn.signIn(APPROVER, WRONG));
        }
    }

    private void lockApproverAtT0() {
        f.clock.set(IamTestFixture.T0);
        failPasswordTimes(5);
    }

    private int remainingAfterWrongReset() {
        Throwable failure = catchAuth(() -> f.verifyPasswordReset.verify(APPROVER, WRONG_CODE));
        return ((OtpWrong) failure).remainingAttempts();
    }

    private AccessToken signInStaff(String identifier) {
        f.startSignIn.signIn(identifier, PASSWORD);
        return f.completeStaffSignIn.verify(identifier, f.sent.last().code());
    }

    private void signInSession(String identifier) {
        Jwt jwt = f.decode(signInStaff(identifier).value());
        f.session.signIn(f.authenticateSession.authenticate(account(identifier).id(), loginAt(jwt)));
    }

    private static AccessToken signedIn(SignInResult result) {
        return ((SignInResult.SignedIn) result).token();
    }

    private static Instant loginAt(Jwt jwt) {
        return Instant.ofEpochMilli(((Number) jwt.getClaim("login_at")).longValue());
    }

    private static Throwable catchAuth(Runnable action) {
        try {
            action.run();
        } catch (AuthError error) {
            return error;
        }
        throw new AssertionError("expected a rule failure");
    }
}
