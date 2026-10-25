package vn.unipass.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.auth.RoleGrantValidity;
import vn.unipass.entity.Permission;
import vn.unipass.entity.Staff;
import vn.unipass.entity.UserRole;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.StaffRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.CurrentUserService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CurrentUserServiceImpl implements CurrentUserService {

    UserAccountRepository userAccountRepository;
    UserRoleRepository userRoleRepository;
    StaffRepository staffRepository;
    Clock clock;

    // Reads the logged-in principal from the security context (srs-01 UP-IAM-14).
    @Override
    public Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    // The UserAccountId of the caller; no session means 401 (UP-IAM-14).
    @Override
    public UUID currentUserId() {
        return currentUser().map(AuthenticatedUser::userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
    }

    // The caller's organization for OWN_ORGANIZATION filters, from tblStaff.OrganizationId; null for a passenger (UP-IAM-05, Q34).
    @Override
    @Transactional(readOnly = true)
    public Integer currentOrganizationId() {
        return staffRepository.findById(currentUserId()).map(Staff::getOrganizationId).orElse(null);
    }

    // True when one of the caller's effective roles grants the permission (UP-IAM-04).
    @Override
    public boolean hasPermission(String permissionCode) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(permissionCode::equals);
    }

    // Loads account state and the roles valid now with their permissions; runs on every authenticated request (UP-IAM-09).
    // Logged at DEBUG because it runs per request; business events are logged by the services that change state.
    @Override
    @Transactional(readOnly = true)
    public Optional<EffectiveAccess> loadEffectiveAccess(UUID userAccountId) {
        log.debug("[CurrentUserService.loadEffectiveAccess] Loading access for user: {}", userAccountId);
        Instant now = clock.instant();
        return userAccountRepository.findById(userAccountId).map(account -> {
            List<UserRole> effective = userRoleRepository.findWithRoleAndPermissions(userAccountId).stream()
                    .filter(grant -> RoleGrantValidity.isEffective(
                            grant.getValidFrom().toInstant(), toInstant(grant.getValidTo()), now))
                    .toList();
            Set<String> roleCodes = effective.stream()
                    .map(grant -> grant.getRole().getRoleCode())
                    .collect(Collectors.toUnmodifiableSet());
            Set<String> permissionCodes = effective.stream()
                    .flatMap(grant -> grant.getRole().getPermissions().stream())
                    .map(Permission::getPermissionCode)
                    .collect(Collectors.toUnmodifiableSet());
            log.debug("[CurrentUserService.loadEffectiveAccess] User {} has roles {}", userAccountId, roleCodes);
            return new EffectiveAccess(account.getStatus(), Boolean.TRUE.equals(account.getMustChangePassword()),
                    roleCodes, permissionCodes);
        });
    }

    private static Instant toInstant(OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }
}
