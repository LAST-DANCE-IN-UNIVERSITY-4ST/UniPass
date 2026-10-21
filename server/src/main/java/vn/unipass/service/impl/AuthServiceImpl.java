package vn.unipass.service.impl;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.RegisterRequest;
import vn.unipass.dto.response.auth.AuthResponse;
import vn.unipass.dto.response.auth.UserResponse;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.UserMapper;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.security.JwtService;
import vn.unipass.service.AuthService;
import vn.unipass.service.SystemLogService;
import vn.unipass.util.SecurityContextService;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class AuthServiceImpl implements AuthService {

    UserAccountRepository userAccountRepository;
    PasswordEncoder passwordEncoder;
    JwtService jwtService;
    UserMapper userMapper;
    SecurityContextService securityContextService;
    SystemLogService systemLogService;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.info("[AuthService.login] Initiating login for identifier: {}", request.getUsername());
        UserAccount user = userAccountRepository.findByLoginIdentifier(request.getUsername())
                .orElseThrow(() -> {
                    log.warn("[AuthService.login] Login failed - user not found: {}", request.getUsername());
                    systemLogService.log("AuthService", "login", "WARN", "Login failed - user not found: " + request.getUsername());
                    return new AppException(ErrorCode.LOGIN_FAILED);
                });

        if (user.getStatus() == UserAccountStatus.LOCKED || user.getStatus() == UserAccountStatus.DISABLED) {
            log.warn("[AuthService.login] Account locked/disabled for identifier: {}", request.getUsername());
            systemLogService.log("AuthService", "login", "WARN", "Account locked: " + request.getUsername());
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            user.setFailedLoginCount((short) (user.getFailedLoginCount() + 1));
            userAccountRepository.save(user);
            log.warn("[AuthService.login] Invalid password attempt count {} for identifier: {}",
                    user.getFailedLoginCount(), request.getUsername());
            systemLogService.log("AuthService", "login", "WARN", "Password mismatch for user: " + request.getUsername());
            throw new AppException(ErrorCode.LOGIN_FAILED);
        }

        user.setFailedLoginCount((short) 0);
        user.setLastLoginAt(OffsetDateTime.now());
        userAccountRepository.save(user);

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        log.info("[AuthService.login] User logged in successfully: {}", request.getUsername());
        systemLogService.log("AuthService", "login", "INFO", "User logged in successfully: " + request.getUsername());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(userMapper.toUserResponse(user))
                .build();
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        log.info("[AuthService.register] Processing registration for identifier: {}", request.getUsername());
        if (userAccountRepository.existsByLoginIdentifier(request.getUsername())) {
            log.warn("[AuthService.register] Registration conflict - user already exists: {}", request.getUsername());
            systemLogService.log("AuthService", "register", "WARN", "User already exists: " + request.getUsername());
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS);
        }

        UUID newId = UUID.randomUUID();
        UserAccount newUser = UserAccount.builder()
                .userAccountId(newId)
                .loginIdentifier(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .userType(UserType.PASSENGER)
                .status(UserAccountStatus.ACTIVE)
                .failedLoginCount((short) 0)
                .createdBy(newId)
                .updatedBy(newId)
                .build();

        UserAccount savedUser = userAccountRepository.save(newUser);
        log.info("[AuthService.register] User registered successfully with id: {}", newId);
        systemLogService.log("AuthService", "register", "INFO", "User registered: " + request.getUsername() + ", id=" + newId);

        return userMapper.toUserResponse(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getMyProfile() {
        UUID currentUserId = securityContextService.getCurrentUserId();
        log.info("[AuthService.getMyProfile] Fetching profile for current user: {}", currentUserId);
        UserAccount user = userAccountRepository.findById(currentUserId)
                .orElseThrow(() -> {
                    log.warn("[AuthService.getMyProfile] User profile not found for id: {}", currentUserId);
                    systemLogService.log("AuthService", "getMyProfile", "WARN", "User not found: " + currentUserId);
                    return new AppException(ErrorCode.USER_NOT_FOUND);
                });

        systemLogService.log("AuthService", "getMyProfile", "INFO", "Fetched profile for id: " + currentUserId);
        return userMapper.toUserResponse(user);
    }
}
