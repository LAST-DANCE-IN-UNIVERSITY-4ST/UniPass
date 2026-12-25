package vn.unipass.database;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.MfaFactor;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Role;
import vn.unipass.entity.Staff;
import vn.unipass.entity.UserAccount;
import vn.unipass.entity.UserRole;
import vn.unipass.enums.FactorType;
import vn.unipass.enums.RoleScopeType;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.repository.MfaFactorRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RoleRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.service.SystemLogService;
import vn.unipass.validator.password.PasswordValidator;

/**
 * Creates missing staff accounts at startup, including a manager for each operator. Email domain and the shared password come from .env;
 * no password or hash is written in migrations or code. Existing manager accounts can receive the new role without changing credentials.
 * Source: srs-01 §3.3, UP-IAM-17; UNI-13 Q59b, Q77, Q78; PLAN §4.1; UNI-64 B17 (STC-003, Q93e); UNI-73 Q1 (SGTVT replaces SXD); UNI-97 Q33, Q39 (a) (FMC-007 AI_TRAINER, FMC-008 AI_APPROVER).
 */
@Slf4j
@Component
public class StaffSeeder implements CommandLineRunner {

    // srs-01 §3.3 rows in order; StaffCode = <OrganizationCode>-<NNN> (Q59b), email local part from code and role (Q78).
    private static final List<SeedStaff> STAFF = List.of(
            new SeedStaff("FMC-001", "FMC", "Quản trị hệ thống", "SYS_ADMIN", "fmc.sys-admin"),
            new SeedStaff("FMC-002", "FMC", "Quản trị tổ chức", "ORG_ADMIN", "fmc.org-admin"),
            new SeedStaff("FMC-003", "FMC", "Người lập kỳ", "CLEARING_OPERATOR", "fmc.clearing-operator"),
            new SeedStaff("FMC-004", "FMC", "Người duyệt bước 1", "CLEARING_APPROVER", "fmc.clearing-approver"),
            new SeedStaff("FMC-005", "FMC", "Chăm sóc khách hàng", "SUPPORT_AGENT", "fmc.support-agent"),
            new SeedStaff("FMC-006", "FMC", "Kiểm toán", "AUDITOR", "fmc.auditor"),
            new SeedStaff("FMC-007", "FMC", "Người huấn luyện AI", "AI_TRAINER", "fmc.ai-trainer"),
            new SeedStaff("FMC-008", "FMC", "Người duyệt model AI", "AI_APPROVER", "fmc.ai-approver"),
            new SeedStaff("SGTVT-001", "SGTVT", "Quản trị tổ chức", "ORG_ADMIN", "sgtvt.org-admin"),
            new SeedStaff("SGTVT-002", "SGTVT", "Người duyệt bước 2", "REGULATOR_APPROVER", "sgtvt.regulator-approver"),
            new SeedStaff("STC-001", "STC", "Quản trị tổ chức", "ORG_ADMIN", "stc.org-admin"),
            new SeedStaff("STC-002", "STC", "Cán bộ xem trợ giá", "FINANCE_VIEWER", "stc.finance-viewer"),
            new SeedStaff("STC-003", "STC", "Người duyệt trợ giá", "FINANCE_APPROVER", "stc.finance-approver"),
            new SeedStaff("TRANSERCO-001", "TRANSERCO", "Quản trị tổ chức", "ORG_ADMIN", "transerco.org-admin"),
            new SeedStaff("TRANSERCO-002", "TRANSERCO", "Kế toán", "OPERATOR_ACCOUNTANT", "transerco.operator-accountant"),
            new SeedStaff("TRANSERCO-003", "TRANSERCO", "Nhân viên quầy", "OPERATOR_STAFF", "transerco.operator-staff"),
            new SeedStaff("TRANSERCO-004", "TRANSERCO", "Quản lý vận hành", "OPERATOR_MANAGER", "transerco.operator-manager"),
            new SeedStaff("METRO-001", "METRO", "Quản trị tổ chức", "ORG_ADMIN", "metro.org-admin"),
            new SeedStaff("METRO-002", "METRO", "Kế toán", "OPERATOR_ACCOUNTANT", "metro.operator-accountant"),
            new SeedStaff("METRO-003", "METRO", "Nhân viên quầy, ga", "OPERATOR_STAFF", "metro.operator-staff"),
            new SeedStaff("METRO-004", "METRO", "Quản lý vận hành", "OPERATOR_MANAGER", "metro.operator-manager"));

    // Short organization names of srs-01 §3.3, used in FullName (Q59b).
    private static final Map<String, String> SHORT_ORGANIZATION_NAMES = Map.of(
            "FMC", "Trung tâm QL&ĐH",
            "SGTVT", "Sở Giao thông Vận tải",
            "STC", "Sở Tài chính",
            "TRANSERCO", "Transerco",
            "METRO", "Metro");

    private final UserAccountRepository userAccountRepository;
    private final StaffRepository staffRepository;
    private final MfaFactorRepository mfaFactorRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final SystemLogService systemLogService;
    private final Clock clock;
    private final String emailDomain;
    private final String password;

    public StaffSeeder(UserAccountRepository userAccountRepository, StaffRepository staffRepository,
            MfaFactorRepository mfaFactorRepository, UserRoleRepository userRoleRepository,
            RoleRepository roleRepository, OrganizationRepository organizationRepository,
            PasswordEncoder passwordEncoder, SystemLogService systemLogService, Clock clock,
            @Value("${unipass.seed.staff-email-domain}") String emailDomain,
            @Value("${unipass.seed.staff-password}") String password) {
        this.userAccountRepository = userAccountRepository;
        this.staffRepository = staffRepository;
        this.mfaFactorRepository = mfaFactorRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.systemLogService = systemLogService;
        this.clock = clock;
        this.emailDomain = emailDomain;
        this.password = password;
    }

    // Seeds missing staff accounts; a blank domain or a password that fails UP-IAM-28 stops the server (Q77 (3)).
    @Override
    @Transactional
    public void run(String... args) {
        log.info("[StaffSeeder.run] Checking {} seed staff accounts", STAFF.size());
        if (emailDomain == null || emailDomain.isBlank()) {
            throw new IllegalStateException("SEED_STAFF_EMAIL_DOMAIN is required");
        }
        PasswordValidator.findViolation(password).ifPresent(reason -> {
            throw new IllegalStateException("SEED_STAFF_PASSWORD does not pass srs-01 UP-IAM-28: " + reason);
        });

        int created = 0;
        for (SeedStaff seed : STAFF) {
            String email = seed.emailLocalPart() + "@" + emailDomain.strip();
            if ("OPERATOR_MANAGER".equals(seed.roleCode()) && reuseManagerAccount(seed, email)) {
                continue;
            }
            if (staffRepository.existsByStaffCode(seed.staffCode())) {
                continue;
            }
            createStaff(seed, email);
            created++;
        }
        log.info("[StaffSeeder.run] Created {} seed staff accounts", created);
        systemLogService.log("StaffSeeder", "run", "INFO", "Seed staff accounts created: " + created);
    }

    // An operator may already have provisioned this login under a different staff code.
    private boolean reuseManagerAccount(SeedStaff seed, String email) {
        UserAccount account = userAccountRepository.findByLoginIdentifier(email).orElse(null);
        if (account == null) {
            return false;
        }
        UUID id = account.getUserAccountId();
        Organization organization = organizationFor(seed);
        if (account.getUserType() != UserType.STAFF || account.getDeletedAt() != null
                || account.getStatus() != UserAccountStatus.ACTIVE
                || staffRepository.findById(id).filter(staff -> staff.getDeletedAt() == null && Boolean.TRUE.equals(staff.getIsActive())
                        && organization.getOrganizationId().equals(staff.getOrganizationId())).isEmpty()) {
            log.warn("[StaffSeeder] Skipping {} because its login is not active staff of the expected operator", seed.staffCode());
            return true;
        }
        // A past grant may have been revoked. Never reopen it on restart.
        if (userRoleRepository.findWithRoleAndPermissions(id).stream()
                .noneMatch(grant -> seed.roleCode().equals(grant.getRole().getRoleCode()))) {
            grantRole(id, seed, organization);
        }
        return true;
    }

    private Organization organizationFor(SeedStaff seed) {
        return organizationRepository.findByOrganizationCode(seed.organizationCode())
                .orElseThrow(() -> new IllegalStateException("Missing organization " + seed.organizationCode()));
    }

    // One seed row: account, staff profile, EMAIL_OTP factor and role grant, all created by SYSTEM (srs-01 §3.3).
    private void createStaff(SeedStaff seed, String email) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        Organization organization = organizationFor(seed);

        // Assigned ids with a null version are persisted as new rows (Hibernate 6.6 does not insert on merge).
        UserAccount account = userAccountRepository.save(UserAccount.builder()
                .userAccountId(UUID.randomUUID())
                .userType(UserType.STAFF)
                .loginIdentifier(email)
                .passwordHash(passwordEncoder.encode(password))
                .status(UserAccountStatus.ACTIVE)
                .mustChangePassword(false)
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());

        // Shared primary key (01 §3, class S).
        staffRepository.save(Staff.builder()
                .staffId(account.getUserAccountId())
                .organizationId(organization.getOrganizationId())
                .staffCode(seed.staffCode())
                .fullName(seed.jobTitle() + " " + SHORT_ORGANIZATION_NAMES.get(seed.organizationCode()))
                .email(email)
                .jobTitle(seed.jobTitle())
                .isActive(true)
                .createdBy(system)
                .updatedBy(system)
                .rowVersion(null)
                .build());

        mfaFactorRepository.save(MfaFactor.builder()
                .userAccountId(account.getUserAccountId())
                .factorType(FactorType.EMAIL_OTP)
                .destination(email)
                .isVerified(false)
                .createdBy(system)
                .updatedBy(system)
                .build());

        grantRole(account.getUserAccountId(), seed, organization);
        log.info("[StaffSeeder.createStaff] Seeded {} with role {}", seed.staffCode(), seed.roleCode());
    }

    private void grantRole(UUID id, SeedStaff seed, Organization organization) {
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        Role role = roleRepository.findByRoleCode(seed.roleCode())
                .orElseThrow(() -> new IllegalStateException("Missing role " + seed.roleCode()));
        userRoleRepository.save(UserRole.builder()
                .userAccountId(id)
                .role(role)
                .organizationId(role.getRoleScopeType() == RoleScopeType.ORGANIZATION
                        ? organization.getOrganizationId() : null)
                .validFrom(OffsetDateTime.now(clock))
                .grantedBy(system)
                .createdBy(system)
                .updatedBy(system)
                .build());
    }

    private record SeedStaff(String staffCode, String organizationCode, String jobTitle, String roleCode,
            String emailLocalPart) {}
}
