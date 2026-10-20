package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.IdGenerator;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.PasswordHasher;
import vn.unipass.clearing.application.port.RoleStore;
import vn.unipass.clearing.application.port.StaffStore;
import vn.unipass.clearing.application.port.StaffStore.StaffProfile;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.RoleScopeType;
import vn.unipass.clearing.domain.model.SystemAccount;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.service.RoleAssignmentGuard;

/** Seeds staff accounts at deployment; there is no public way to create STAFF. Source: srs-01 UP-IAM-17, §3.3, SPECS P3, P4. */
@Service
public class SeedStaffAccounts {

    private static final String SYS_ADMIN = "SYS_ADMIN";

    private final UserAccountStore accounts;
    private final StaffStore staff;
    private final MfaFactorStore factors;
    private final RoleStore roles;
    private final PasswordHasher passwords;
    private final IdGenerator ids;
    private final Clock clock;

    /** Wires the stores, hasher, id source and clock. Source: P4. */
    public SeedStaffAccounts(UserAccountStore accounts, StaffStore staff, MfaFactorStore factors, RoleStore roles,
            PasswordHasher passwords, IdGenerator ids, Clock clock) {
        this.accounts = accounts;
        this.staff = staff;
        this.factors = factors;
        this.roles = roles;
        this.passwords = passwords;
        this.ids = ids;
        this.clock = clock;
    }

    /**
     * For each seed: checks the grant (own organization, maker/checker split), creates the account if missing
     * (ACTIVE STAFF, staff row, verified EMAIL_OTP factor, initial password from .env), then grants the role if not held.
     * An existing account keeps its password. SYS_ADMIN is granted by SYSTEM, every other role by SYS_ADMIN.
     * Source: UP-IAM-05, UP-IAM-08, UP-IAM-15, UP-IAM-17, P4.
     */
    @Transactional
    public void seed(List<StaffSeed> seeds, String initialPassword) {
        AuditStamp bySystem = new AuditStamp(SystemAccount.ID, clock.instant());
        UUID grantor = SystemAccount.ID;
        for (StaffSeed seed : seeds) {
            UUID accountId = seedOne(seed, initialPassword, grantor, bySystem);
            if (SYS_ADMIN.equals(seed.roleCode())) {
                grantor = accountId;
            }
        }
    }

    /** Seeds one account and its role; a rejected grant writes nothing for that seed. Source: UP-IAM-05, UP-IAM-08, P4. */
    private UUID seedOne(StaffSeed seed, String initialPassword, UUID grantor, AuditStamp stamp) {
        Optional<UserAccount> existing = accounts.findByLoginIdentifier(seed.email());
        int staffOrganization = existing.flatMap(a -> boxed(staff.findOrganizationId(a.id())))
                .orElseGet(() -> organizationIdOf(seed.organizationCode()));
        RoleDefinition role = roles.findByCode(seed.roleCode())
                .orElseThrow(() -> new IllegalStateException("role is not seeded: " + seed.roleCode()));
        Integer grantOrganization = role.scopeType() == RoleScopeType.ORGANIZATION
                ? organizationIdOf(seed.roleOrganizationCode())
                : null;
        List<String> held = existing.map(a -> heldRoleCodes(a.id(), stamp.at())).orElse(List.of());
        if (held.contains(role.code())) {
            return existing.get().id();
        }
        RoleAssignmentGuard.check(staffOrganization, held, role, grantOrganization);

        UserAccount account = existing.orElseGet(() -> createAccount(seed, staffOrganization, initialPassword, stamp));
        UUID grantedBy = SYS_ADMIN.equals(role.code()) ? SystemAccount.ID : grantor;
        roles.grant(account.id(), new RoleGrant(role, grantOrganization, stamp.at(), null), grantedBy, stamp);
        return account.id();
    }

    /** Writes the ACTIVE STAFF account, its staff row, and its verified EMAIL_OTP factor. Source: srs-01 §3.3, UP-IAM-03, P3. */
    private UserAccount createAccount(StaffSeed seed, int organizationId, String initialPassword, AuditStamp stamp) {
        UserAccount account = UserAccount.newStaff(ids.next(), seed.email(), passwords.hash(initialPassword), stamp.at());
        accounts.save(account, stamp);
        staff.create(new StaffProfile(account.id(), organizationId, seed.staffCode(), seed.fullName(), seed.email(),
                seed.jobTitle(), true), stamp);
        factors.save(MfaFactor.create(ids.next(), account.id(), FactorType.EMAIL_OTP, seed.email(), true), stamp);
        return account;
    }

    /** Codes of the roles the account holds now. Source: UP-IAM-08, UP-IAM-09. */
    private List<String> heldRoleCodes(UUID accountId, Instant now) {
        return roles.findGrants(accountId).stream()
                .filter(g -> g.isEffectiveAt(now))
                .map(g -> g.role().code())
                .toList();
    }

    /** Id of an organization seeded by V14. Source: P2. */
    private int organizationIdOf(String organizationCode) {
        return staff.findOrganizationIdByCode(organizationCode)
                .orElseThrow(() -> new IllegalStateException("organization is not seeded: " + organizationCode));
    }

    /** Converts an optional int for chaining with Optional. Source: rule unipass-backend (no null). */
    private static Optional<Integer> boxed(OptionalInt value) {
        return value.isPresent() ? Optional.of(value.getAsInt()) : Optional.empty();
    }
}
