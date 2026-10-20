package vn.unipass.clearing.adapter.persistence.mapper;

import java.util.stream.Collectors;
import vn.unipass.clearing.adapter.persistence.entity.MfaFactorEntity;
import vn.unipass.clearing.adapter.persistence.entity.PermissionEntity;
import vn.unipass.clearing.adapter.persistence.entity.RoleEntity;
import vn.unipass.clearing.adapter.persistence.entity.UserAccountEntity;
import vn.unipass.clearing.adapter.persistence.entity.UserRoleEntity;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.UserAccount;

/** Converts between login entities and domain models; no rule lives here. Source: rule unipass-spring-boot (Web, Persistence). */
public final class IamPersistenceMapper {

    private IamPersistenceMapper() {
    }

    /** Builds the domain account from its row. Source: 01 §4.1. */
    public static UserAccount toDomain(UserAccountEntity e) {
        return new UserAccount(e.getId(), e.getUserType(), e.getLoginIdentifier(), e.getPasswordHash(), e.getStatus(),
                e.getFailedLoginCount(), e.getLockedUntil(), e.getLastLoginAt(), e.getPasswordChangedAt(),
                e.isMustChangePassword());
    }

    /** Copies the domain account onto its row with the update stamp. Source: 01 §4.1. */
    public static void copy(UserAccount a, UserAccountEntity e, AuditStamp stamp) {
        e.update(a.passwordHash().orElse(null), a.status(), (short) a.failedLoginCount(), a.lockedUntil().orElse(null),
                a.lastLoginAt().orElse(null), a.passwordChangedAt().orElse(null), a.mustChangePassword(), stamp.at(),
                stamp.actor());
    }

    /** Builds the domain factor from its row. Source: 01 §4.5. */
    public static MfaFactor toDomain(MfaFactorEntity e) {
        return new MfaFactor(e.getId(), e.getUserAccountId(), e.getFactorType(), e.getDestination(), e.getOtpHash(),
                e.getOtpExpiresAt(), e.getOtpFailedCount(), e.isVerified());
    }

    /** Copies the domain factor onto its row with the update stamp. Source: 01 §4.5. */
    public static void copy(MfaFactor f, MfaFactorEntity e, AuditStamp stamp) {
        e.update(f.destination().orElse(null), f.otpHash().orElse(null), f.otpExpiresAt().orElse(null),
                (short) f.otpFailedCount(), f.verified(), stamp.at(), stamp.actor());
    }

    /** Builds the domain role with its permission codes. Source: 01 §4.6, §4.8. */
    public static RoleDefinition toDomain(RoleEntity e) {
        return new RoleDefinition(e.getId(), e.getCode(), e.getScopeType(), e.getDataScope(),
                e.getPermissions().stream().map(PermissionEntity::getCode).collect(Collectors.toSet()));
    }

    /** Builds the domain grant from its row. Source: 01 §4.9. */
    public static RoleGrant toDomain(UserRoleEntity e) {
        return new RoleGrant(toDomain(e.getRole()), e.getOrganizationId(), e.getValidFrom(), e.getValidTo());
    }
}
