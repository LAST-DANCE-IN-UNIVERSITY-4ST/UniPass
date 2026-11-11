package vn.unipass.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.EmailAddress;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpState;
import vn.unipass.domain.auth.OtpVerification;
import vn.unipass.dto.request.auth.ChangePasswordRequest;
import vn.unipass.dto.request.auth.EmailRequest;
import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.OtpVerifyRequest;
import vn.unipass.dto.request.auth.PassengerRegisterRequest;
import vn.unipass.dto.request.auth.PassengerVerifyRequest;
import vn.unipass.dto.request.auth.ResetPasswordRequest;
import vn.unipass.dto.response.auth.CurrentUserResponse;
import vn.unipass.dto.response.auth.LoginResponse;
import vn.unipass.entity.MfaFactor;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.Role;
import vn.unipass.entity.Staff;
import vn.unipass.entity.UserAccount;
import vn.unipass.entity.UserRole;
import vn.unipass.enums.FactorType;
import vn.unipass.enums.PassengerStatus;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.enums.SessionRevokeReason;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.UserMapper;
import vn.unipass.repository.MfaFactorRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.RoleRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.service.AuthService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.CurrentUserService.EffectiveAccess;
import vn.unipass.service.OtpService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.UserSessionService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthServiceImpl implements AuthService {

    // UNI-13 Q70: language of a new passenger profile.
    private static final String DEFAULT_LANGUAGE = "vi";

    UserAccountRepository userAccountRepository;
    MfaFactorRepository mfaFactorRepository;
    StaffRepository staffRepository;
    OrganizationRepository organizationRepository;
    PassengerRepository passengerRepository;
    RoleRepository roleRepository;
    UserRoleRepository userRoleRepository;
    OtpService otpService;
    UserSessionService userSessionService;
    CurrentUserService currentUserService;
    UserMapper userMapper;
    PasswordEncoder passwordEncoder;
    AuthProperties authProperties;
    SystemLogService systemLogService;
    Clock clock;

    // =====================================================================
    // Login
    // =====================================================================

    // Shared login: finds the account by email (UP-IAM-26, Q80). A locked account is refused even with the right
    // password; a wrong password counts toward the lock and reads the same for staff and passengers (UP-IAM-12, Q68).
    // After the right password: staff get a LOGIN code and no session (UP-IAM-21); a passenger gets a 30-day session
    // (UP-IAM-24). SERVICE accounts, SYSTEM included, are refused as a wrong password.
    // Failure counts are kept when the call ends with an error, hence noRollbackFor.
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.login] Login for: {}", email);
        UserAccount account = loginAccount(email)
                .orElseThrow(() -> {
                    log.warn("[AuthService.login] Unknown or non-login email: {}", email);
                    systemLogService.log("AuthService", "login", "WARN", "Unknown or non-login email: " + email);
                    return new AppException(ErrorCode.LOGIN_FAILED);
                });
        Instant now = clock.instant();
        rejectIfLocked(account, now, "login");

        if (account.getPasswordHash() == null
                || !passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            account.applyLoginAttempts(account.loginAttempts().recordFailure(now, authProperties.loginRules()));
            userAccountRepository.save(account);
            log.warn("[AuthService.login] Wrong password for {}, failures={}", email, account.getFailedLoginCount());
            systemLogService.log("AuthService", "login", "WARN",
                    "Wrong password for user " + account.getUserAccountId() + ", failures=" + account.getFailedLoginCount());
            throw new AppException(ErrorCode.LOGIN_FAILED);
        }

        if (account.getUserType() == UserType.STAFF) {
            return authProperties.staffLoginOtpEnabled()
                    ? startStaffOtp(account)
                    : startStaffSessionWithoutOtp(account, httpRequest, httpResponse);
        }
        return startPassengerSession(account, httpRequest, httpResponse);
    }

    // Staff step 2: a right LOGIN code before expiry creates the staff session; a wrong code counts on the code
    // and on the account (UP-IAM-12, UP-IAM-21). The first right code marks the factor verified.
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public CurrentUserResponse verifyLoginOtp(OtpVerifyRequest request, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.verifyLoginOtp] Login step 2 for: {}", email);
        UserAccount account = userAccountRepository.findByLoginIdentifier(email)
                .filter(found -> found.getUserType() == UserType.STAFF)
                .orElseThrow(() -> new AppException(ErrorCode.OTP_NOT_AVAILABLE));
        Instant now = clock.instant();
        rejectIfLocked(account, now, "verifyLoginOtp");
        rejectIfStaffNotActive(account);

        if (!authProperties.staffLoginOtpEnabled()) {
            log.warn("[AuthService.verifyLoginOtp] Staff OTP login is off, no code to verify for: {}", email);
            throw new AppException(ErrorCode.OTP_NOT_AVAILABLE);
        }
        MfaFactor factor = emailFactor(account);
        OtpVerification.Result result = otpService.verify(factor, request.getCode(), OtpPurpose.LOGIN);
        switch (result) {
            case ACCEPTED -> {
                otpService.consume(factor);
                factor.setIsVerified(true);
                mfaFactorRepository.save(factor);
                recordSuccessfulLogin(account);
                userSessionService.startSession(account, httpRequest, httpResponse);
                log.info("[AuthService.verifyLoginOtp] Staff logged in: {}", account.getUserAccountId());
                systemLogService.log("AuthService", "verifyLoginOtp", "INFO", "Staff logged in: " + account.getUserAccountId());
                return describe(account);
            }
            case WRONG_CODE -> {
                account.applyLoginAttempts(account.loginAttempts().recordFailure(now, authProperties.loginRules()));
                userAccountRepository.save(account);
                log.warn("[AuthService.verifyLoginOtp] Wrong code for {}, failures={}", email, account.getFailedLoginCount());
                throw new AppException(ErrorCode.OTP_INVALID);
            }
            case EXPIRED -> throw new AppException(ErrorCode.OTP_EXPIRED);
            default -> throw new AppException(ErrorCode.OTP_NOT_AVAILABLE);
        }
    }

    // Resend button on the OTP screen: sends a new LOGIN code only when one is pending, within the resend
    // limits; the answer is the same whether a mail was sent or not (UNI-13 Q64b, UP-IAM-22).
    @Override
    @Transactional
    public void resendLoginOtp(EmailRequest request) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.resendLoginOtp] Resend requested for: {}", email);
        if (!authProperties.staffLoginOtpEnabled()) {
            log.info("[AuthService.resendLoginOtp] Staff OTP login is off, nothing sent");
            return;
        }
        Optional<MfaFactor> factor = userAccountRepository.findByLoginIdentifier(email)
                .filter(found -> found.getUserType() == UserType.STAFF)
                .filter(found -> found.getStatus() == UserAccountStatus.ACTIVE)
                .filter(found -> !found.loginAttempts().isLocked(clock.instant()))
                .flatMap(this::emailFactorOf)
                .filter(found -> found.getOtpHash() != null && found.getOtpPurpose() == OtpPurpose.LOGIN);
        if (factor.isEmpty()) {
            log.info("[AuthService.resendLoginOtp] No pending LOGIN code, nothing sent");
            return;
        }
        OtpState.SendDecision decision = otpService.issueAndSend(factor.get(), OtpPurpose.LOGIN);
        log.info("[AuthService.resendLoginOtp] Resend decision: {}", decision);
    }

    // =====================================================================
    // Passenger sign-up
    // =====================================================================

    // Creates a PENDING passenger account and emails a REGISTER code; the full name is not stored yet (UP-IAM-18, Q44).
    // An email of any existing account, staff included, is refused; only a PENDING passenger account older than
    // 24 hours is reused with the new password (UP-IAM-26, Q42, Q80).
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public void register(PassengerRegisterRequest request) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.register] Sign-up for: {}", email);
        Instant now = clock.instant();

        Optional<UserAccount> existing = userAccountRepository.findByLoginIdentifier(email);
        UserAccount account;
        if (existing.isPresent()) {
            account = existing.get();
            // The refusal never says whether the email belongs to staff or a passenger (UP-IAM-26, Q80).
            boolean reusable = account.getUserType() == UserType.PASSENGER
                    && account.getStatus() == UserAccountStatus.PENDING
                    && now.isAfter(account.getCreatedAt().toInstant().plus(authProperties.passengerPendingReuseAfter()));
            if (!reusable) {
                log.warn("[AuthService.register] Email already registered: {}", email);
                systemLogService.log("AuthService", "register", "WARN", "Email already registered: " + email);
                throw new AppException(ErrorCode.EMAIL_ALREADY_REGISTERED);
            }
            account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            account.setUpdatedBy(account.getUserAccountId());
            account = userAccountRepository.save(account);
        } else {
            // CreatedBy is the account itself, so the id is assigned before the insert (Q70).
            UUID id = UUID.randomUUID();
            account = userAccountRepository.save(UserAccount.builder()
                    .userAccountId(id)
                    .userType(UserType.PASSENGER)
                    .loginIdentifier(email)
                    .passwordHash(passwordEncoder.encode(request.getPassword()))
                    .status(UserAccountStatus.PENDING)
                    .mustChangePassword(false)
                    .createdBy(id)
                    .updatedBy(id)
                    .rowVersion(null)
                    .build());
        }

        UUID userId = account.getUserAccountId();
        MfaFactor factor = emailFactorOf(account).orElseGet(() -> MfaFactor.builder()
                .userAccountId(userId)
                .factorType(FactorType.EMAIL_OTP)
                .isVerified(false)
                .createdBy(userId)
                .updatedBy(userId)
                .build());
        factor.setDestination(email);
        factor = mfaFactorRepository.save(factor);

        throwIfSendRefused(otpService.issueAndSend(factor, OtpPurpose.REGISTER));
        log.info("[AuthService.register] REGISTER code sent to user: {}", userId);
        systemLogService.log("AuthService", "register", "INFO", "Passenger registered (PENDING): " + userId);
    }

    // A right REGISTER code activates the account, grants PASSENGER (granted by SYSTEM), creates tblPassenger with the
    // name the screen sends again, and logs the passenger in at once (UP-IAM-18, UP-IAM-24, Q44, Q48, Q70).
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public CurrentUserResponse verifyRegistration(PassengerVerifyRequest request, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.verifyRegistration] Verify sign-up for: {}", email);
        UserAccount account = pendingPassenger(email);
        MfaFactor factor = emailFactorOf(account)
                .orElseThrow(() -> new AppException(ErrorCode.NO_PENDING_REGISTRATION));

        OtpVerification.Result result = otpService.verify(factor, request.getCode(), OtpPurpose.REGISTER);
        switch (result) {
            case ACCEPTED -> {
                UUID userId = account.getUserAccountId();
                OffsetDateTime now = OffsetDateTime.now(clock);
                otpService.consume(factor);
                factor.setIsVerified(true);
                mfaFactorRepository.save(factor);

                account.setStatus(UserAccountStatus.ACTIVE);
                account.setLastLoginAt(now);
                account.setUpdatedBy(userId);
                userAccountRepository.save(account);

                Role passengerRole = roleRepository.findByRoleCode("PASSENGER")
                        .orElseThrow(() -> new IllegalStateException("Missing role PASSENGER"));
                userRoleRepository.save(UserRole.builder()
                        .userAccountId(userId)
                        .role(passengerRole)
                        .validFrom(now)
                        .grantedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                        .createdBy(UserAccount.SYSTEM_ACCOUNT_ID)
                        .updatedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                        .build());

                passengerRepository.save(Passenger.builder()
                        .userAccountId(userId)
                        .fullName(request.getFullName().strip())
                        .email(email)
                        .verificationLevel(PassengerVerificationLevel.EMAIL_OTP)
                        .status(PassengerStatus.ACTIVE)
                        .preferredLanguage(DEFAULT_LANGUAGE)
                        .createdBy(userId)
                        .updatedBy(userId)
                        .build());

                userSessionService.startSession(account, httpRequest, httpResponse);
                log.info("[AuthService.verifyRegistration] Passenger activated: {}", userId);
                systemLogService.log("AuthService", "verifyRegistration", "INFO", "Passenger activated: " + userId);
                return describe(account);
            }
            case WRONG_CODE -> {
                log.warn("[AuthService.verifyRegistration] Wrong code for: {}", email);
                throw new AppException(ErrorCode.OTP_INVALID);
            }
            case EXPIRED -> throw new AppException(ErrorCode.OTP_EXPIRED);
            default -> throw new AppException(ErrorCode.OTP_NOT_AVAILABLE);
        }
    }

    // Sends a new REGISTER code to a PENDING passenger within the resend limits (UP-IAM-22).
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public void resendRegistrationOtp(EmailRequest request) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.resendRegistrationOtp] Resend sign-up code for: {}", email);
        UserAccount account = pendingPassenger(email);
        MfaFactor factor = emailFactorOf(account)
                .orElseThrow(() -> new AppException(ErrorCode.NO_PENDING_REGISTRATION));
        throwIfSendRefused(otpService.issueAndSend(factor, OtpPurpose.REGISTER));
        log.info("[AuthService.resendRegistrationOtp] REGISTER code resent to user: {}", account.getUserAccountId());
    }

    // =====================================================================
    // Forgot password
    // =====================================================================

    // Emails a RESET_PASSWORD code that replaces any pending code, also a LOGIN code (UP-IAM-13, Q54).
    // The caller always gets the same answer: unknown email, SERVICE account, refused send (Q66).
    // Only ACTIVE staff and passenger accounts receive a code; a locked account is ACTIVE with LockedUntil set (Q67).
    @Override
    @Transactional
    public void requestPasswordReset(EmailRequest request) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.requestPasswordReset] Reset requested for: {}", email);
        Optional<MfaFactor> factor = loginAccount(email)
                .filter(account -> account.getStatus() == UserAccountStatus.ACTIVE)
                .flatMap(this::emailFactorOf);
        if (factor.isEmpty()) {
            log.info("[AuthService.requestPasswordReset] No active login account, nothing sent");
            systemLogService.log("AuthService", "requestPasswordReset", "INFO",
                    "Reset requested for unknown or inactive email, nothing sent");
            return;
        }
        OtpState.SendDecision decision = otpService.issueAndSend(factor.get(), OtpPurpose.RESET_PASSWORD);
        log.info("[AuthService.requestPasswordReset] Send decision: {}", decision);
    }

    // Checks the reset code without using it, so the next screen can ask for the new password (Q79 (a)).
    // A wrong code counts on the code only (01 §4.5).
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public void verifyPasswordResetOtp(OtpVerifyRequest request) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.verifyPasswordResetOtp] Code check for: {}", email);
        MfaFactor factor = resetFactor(email);
        throwUnlessAccepted(otpService.verify(factor, request.getCode(), OtpPurpose.RESET_PASSWORD));
        log.info("[AuthService.verifyPasswordResetOtp] Code valid for: {}", email);
    }

    // Sets the new password with the code: the code is used once, the lock opens, the failure count and
    // MustChangePassword reset, and every session of the account is deleted (UP-IAM-13, UP-IAM-25, Q49).
    // A weak password is refused by @StrongPassword before this runs, so the code stays usable (PLAN §4).
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public void resetPassword(ResetPasswordRequest request) {
        String email = EmailAddress.of(request.getEmail()).value();
        log.info("[AuthService.resetPassword] Reset for: {}", email);
        MfaFactor factor = resetFactor(email);
        throwUnlessAccepted(otpService.verify(factor, request.getCode(), OtpPurpose.RESET_PASSWORD));

        otpService.consume(factor);
        UserAccount account = userAccountRepository.findById(factor.getUserAccountId())
                .orElseThrow(() -> new AppException(ErrorCode.OTP_NOT_AVAILABLE));
        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        account.applyLoginAttempts(account.loginAttempts().clear());
        account.setMustChangePassword(false);
        account.setPasswordChangedAt(OffsetDateTime.now(clock));
        account.setUpdatedBy(account.getUserAccountId());
        userAccountRepository.save(account);
        userSessionService.revokeAll(account.getUserAccountId(), SessionRevokeReason.PASSWORD_CHANGED, null);
        log.info("[AuthService.resetPassword] Password reset for user: {}", account.getUserAccountId());
        systemLogService.log("AuthService", "resetPassword", "INFO", "Password reset for user " + account.getUserAccountId());
    }

    // =====================================================================
    // Logged in
    // =====================================================================

    // Returns the logged-in user with roles and permissions valid now (UP-IAM-04, UP-IAM-09).
    @Override
    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser() {
        UUID userId = currentUserService.currentUserId();
        log.info("[AuthService.getCurrentUser] Fetching current user: {}", userId);
        UserAccount account = userAccountRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("[AuthService.getCurrentUser] User not found: {}", userId);
                    systemLogService.log("AuthService", "getCurrentUser", "WARN", "User not found: " + userId);
                    return new AppException(ErrorCode.USER_NOT_FOUND);
                });
        CurrentUserResponse response = describe(account);
        log.info("[AuthService.getCurrentUser] Returned current user: {}", userId);
        return response;
    }

    // Deletes the current session at once and clears the cookie; the old session ID is refused afterwards (UP-IAM-25).
    @Override
    public void logout(HttpServletRequest request) {
        log.info("[AuthService.logout] Logout requested");
        Optional<UUID> owner = userSessionService.endCurrentSession(request);
        log.info("[AuthService.logout] Session ended for user: {}", owner.orElse(null));
        systemLogService.log("AuthService", "logout", "INFO",
                "Session revoked for user " + owner.orElse(null) + ", reason=" + SessionRevokeReason.LOGOUT);
    }

    // Changes the password with the current one; clears MustChangePassword and deletes every other session (UP-IAM-25, 27).
    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request, HttpServletRequest httpRequest) {
        UUID userId = currentUserService.currentUserId();
        log.info("[AuthService.changePassword] Password change requested by user: {}", userId);
        UserAccount account = userAccountRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getCurrentPassword(), account.getPasswordHash())) {
            log.warn("[AuthService.changePassword] Wrong current password for user: {}", userId);
            systemLogService.log("AuthService", "changePassword", "WARN", "Wrong current password: " + userId);
            throw new AppException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
        }
        if (passwordEncoder.matches(request.getNewPassword(), account.getPasswordHash())) {
            log.warn("[AuthService.changePassword] New password equals current for user: {}", userId);
            throw new AppException(ErrorCode.NEW_PASSWORD_SAME_AS_CURRENT);
        }

        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        account.setMustChangePassword(false);
        account.setPasswordChangedAt(OffsetDateTime.now(clock));
        account.setUpdatedBy(userId);
        userAccountRepository.save(account);

        HttpSession session = httpRequest.getSession(false);
        userSessionService.revokeAll(userId, SessionRevokeReason.PASSWORD_CHANGED, session == null ? null : session.getId());
        log.info("[AuthService.changePassword] Password changed for user: {}", userId);
        systemLogService.log("AuthService", "changePassword", "INFO", "Password changed for user " + userId);
    }

    // =====================================================================
    // Shared steps
    // =====================================================================

    // Staff after the right password: email a LOGIN code; the failure count is reset only after the OTP (UP-IAM-12, 21).
    private LoginResponse startStaffOtp(UserAccount account) {
        rejectIfStaffNotActive(account);
        throwIfSendRefused(otpService.issueAndSend(emailFactor(account), OtpPurpose.LOGIN));
        log.info("[AuthService.login] LOGIN code sent to staff: {}", account.getUserAccountId());
        return LoginResponse.builder().otpRequired(true).build();
    }

    // Demo mode (AUTH_STAFF_LOGIN_OTP_ENABLED=false): staff after the right password get the session at once; lock,
    // active-state and must-change-password rules stay as with OTP; IsVerified is untouched (UNI-76 Q5, Q9).
    private LoginResponse startStaffSessionWithoutOtp(UserAccount account, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        rejectIfStaffNotActive(account);
        recordSuccessfulLogin(account);
        userSessionService.startSession(account, httpRequest, httpResponse);
        log.info("[AuthService.login] Staff logged in without OTP: {}", account.getUserAccountId());
        systemLogService.log("AuthService", "login", "INFO", "Staff logged in without OTP: " + account.getUserAccountId());
        return LoginResponse.builder().otpRequired(false).user(describe(account)).build();
    }

    // Passenger after the right password: account states are told apart only now (Q68), then the session starts (UP-IAM-24).
    private LoginResponse startPassengerSession(UserAccount account, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        switch (account.getStatus()) {
            case DISABLED -> throw new AppException(ErrorCode.ACCOUNT_DISABLED);
            case PENDING -> throw new AppException(ErrorCode.ACCOUNT_PENDING_VERIFICATION);
            case ACTIVE -> { }
            default -> throw new AppException(ErrorCode.LOGIN_FAILED);
        }
        recordSuccessfulLogin(account);
        userSessionService.startSession(account, httpRequest, httpResponse);
        log.info("[AuthService.login] Passenger logged in: {}", account.getUserAccountId());
        systemLogService.log("AuthService", "login", "INFO", "Passenger logged in: " + account.getUserAccountId());
        return LoginResponse.builder().otpRequired(false).user(describe(account)).build();
    }

    // Builds the current-user view: staff name and organization from tblStaff, passenger name from tblPassenger (Q34).
    private CurrentUserResponse describe(UserAccount account) {
        UUID userId = account.getUserAccountId();
        EffectiveAccess access = currentUserService.loadEffectiveAccess(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        String fullName = null;
        Integer organizationId = null;
        String organizationCode = null;
        String organizationType = null;
        if (account.getUserType() == UserType.STAFF) {
            Optional<Staff> staff = staffRepository.findById(userId);
            fullName = staff.map(Staff::getFullName).orElse(null);
            organizationId = staff.map(Staff::getOrganizationId).orElse(null);
            if (organizationId != null) {
                Optional<Organization> org = organizationRepository.findById(organizationId);
                organizationCode = org.map(Organization::getOrganizationCode).orElse(null);
                organizationType = org.map(Organization::getOrganizationType).orElse(null);
            }
        } else if (account.getUserType() == UserType.PASSENGER) {
            fullName = passengerRepository.findByUserAccountId(userId).map(Passenger::getFullName).orElse(null);
        }
        return userMapper.toCurrentUserResponse(account, fullName, organizationId, organizationCode, organizationType,
                access.roleCodes(), access.permissionCodes());
    }

    private void recordSuccessfulLogin(UserAccount account) {
        account.applyLoginAttempts(account.loginAttempts().recordSuccess());
        account.setLastLoginAt(OffsetDateTime.now(clock));
        account.setUpdatedBy(account.getUserAccountId());
        userAccountRepository.save(account);
    }

    private void rejectIfLocked(UserAccount account, Instant now, String method) {
        if (account.loginAttempts().isLocked(now)) {
            log.warn("[AuthService.{}] Account locked: {}", method, account.getUserAccountId());
            systemLogService.log("AuthService", method, "WARN", "Account locked: " + account.getUserAccountId());
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }
    }

    // Q68: a disabled staff account gets its own message; any other non-active state reads as a failed login.
    private void rejectIfStaffNotActive(UserAccount account) {
        if (account.getStatus() == UserAccountStatus.DISABLED) {
            log.warn("[AuthService] Account disabled: {}", account.getUserAccountId());
            throw new AppException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (account.getStatus() != UserAccountStatus.ACTIVE) {
            throw new AppException(ErrorCode.LOGIN_FAILED);
        }
    }

    // Staff or passenger account of this email; SERVICE accounts never log in (UP-IAM-26).
    private Optional<UserAccount> loginAccount(String email) {
        return userAccountRepository.findByLoginIdentifier(email)
                .filter(account -> account.getUserType() != UserType.SERVICE);
    }

    private UserAccount pendingPassenger(String email) {
        return userAccountRepository.findByLoginIdentifier(email)
                .filter(account -> account.getUserType() == UserType.PASSENGER)
                .filter(account -> account.getStatus() == UserAccountStatus.PENDING)
                .orElseThrow(() -> {
                    log.warn("[AuthService] No pending sign-up for: {}", email);
                    return new AppException(ErrorCode.NO_PENDING_REGISTRATION);
                });
    }

    private MfaFactor resetFactor(String email) {
        return loginAccount(email)
                .flatMap(this::emailFactorOf)
                .orElseThrow(() -> new AppException(ErrorCode.OTP_NOT_AVAILABLE));
    }

    private MfaFactor emailFactor(UserAccount account) {
        return emailFactorOf(account)
                .orElseThrow(() -> new IllegalStateException("Staff account without EMAIL_OTP factor: "
                        + account.getUserAccountId()));
    }

    private Optional<MfaFactor> emailFactorOf(UserAccount account) {
        return mfaFactorRepository.findByUserAccountIdAndFactorType(account.getUserAccountId(), FactorType.EMAIL_OTP);
    }

    private static void throwIfSendRefused(OtpState.SendDecision decision) {
        switch (decision) {
            case RESEND_TOO_SOON -> throw new AppException(ErrorCode.OTP_RESEND_TOO_SOON);
            case SEND_LIMIT_EXCEEDED -> throw new AppException(ErrorCode.OTP_SEND_LIMIT_EXCEEDED);
            default -> { }
        }
    }

    // A code of another purpose reads as "no pending code" and does not count as a failure (PLAN §4).
    private static void throwUnlessAccepted(OtpVerification.Result result) {
        switch (result) {
            case ACCEPTED -> { }
            case WRONG_CODE -> throw new AppException(ErrorCode.OTP_INVALID);
            case EXPIRED -> throw new AppException(ErrorCode.OTP_EXPIRED);
            default -> throw new AppException(ErrorCode.OTP_NOT_AVAILABLE);
        }
    }
}
