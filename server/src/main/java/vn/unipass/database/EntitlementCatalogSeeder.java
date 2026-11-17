package vn.unipass.database;

import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.UserAccount;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.service.SystemLogService;

/**
 * Seeds entitlement catalog when empty. Source: docs/database/03 §4.4; UNI-100 Q1 a; UNI-102 Q1 a (evidence types).
 */
@Component
@Order(45)
@Slf4j
@ConditionalOnProperty(name = "unipass.seed.entitlement-catalog.enabled", havingValue = "true")
public class EntitlementCatalogSeeder implements ApplicationRunner {

    private final EntitlementTypeRepository entitlementTypeRepository;
    private final JdbcTemplate jdbcTemplate;
    private final SystemLogService systemLogService;

    public EntitlementCatalogSeeder(EntitlementTypeRepository entitlementTypeRepository, JdbcTemplate jdbcTemplate,
            SystemLogService systemLogService) {
        this.entitlementTypeRepository = entitlementTypeRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.systemLogService = systemLogService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (entitlementTypeRepository.count() > 0) {
            ensureMissingEvidenceTypes();
            ensureImpossibleTravelFraudModel();
            log.info("[EntitlementCatalogSeeder.run] Catalog already present; ensured evidence types and fraud model");
            return;
        }
        Integer legalDocId = jdbcTemplate.queryForObject(
                "select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025' limit 1",
                Integer.class);
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        insertType("FREE_ELDERLY", "FREE", true, (short) 60, null, false, null, legalDocId, system);
        insertType("FREE_CHILD_UNDER6", "FREE", true, null, (short) 6, false, null, legalDocId, system);
        insertType("FREE_POOR", "FREE", false, null, null, true, null, legalDocId, system);
        insertType("PRIORITY_STUDENT", "PRIORITY", false, null, null, true, (short) 12, legalDocId, system);
        insertType("FREE_DISABLED", "FREE", false, null, null, true, null, legalDocId, system);
        insertType("FREE_MERIT", "FREE", false, null, null, true, null, legalDocId, system);
        insertType("PRIORITY_IZ_WORKER", "PRIORITY", false, null, null, true, null, legalDocId, system);

        ensureImpossibleTravelFraudModel();
        log.info("[EntitlementCatalogSeeder.run] Seeded entitlement types and fraud model");
        systemLogService.log("EntitlementCatalogSeeder", "run", "INFO", "Entitlement catalog seeded");
    }

    /** Idempotent: tap ALIGHT/BOARD needs ACTIVE IMPOSSIBLE_TRAVEL_RULE (srs-10b UP-AI-03). */
    private void ensureImpossibleTravelFraudModel() {
        Boolean fraudExists = jdbcTemplate.queryForObject(
                "select exists(select 1 from tblAiModelRegistry where ModelCode = 'IMPOSSIBLE_TRAVEL_RULE')", Boolean.class);
        if (Boolean.TRUE.equals(fraudExists)) {
            return;
        }
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        jdbcTemplate.update(
                "insert into tblAiModelRegistry (ModelId, ModelCode, ModelVersion, ModelPurpose, Algorithm, Status, "
                        + "ActivatedAt, CreatedBy, UpdatedBy) values (2, 'IMPOSSIBLE_TRAVEL_RULE', '1.0.0', 'FRAUD', "
                        + "'RULE', 'ACTIVE', now(), ?, ?)",
                system, system);
    }

    /** Idempotent add of UNI-102 evidence types and student validity months when catalog already exists. */
    private void ensureMissingEvidenceTypes() {
        Integer legalDocId = jdbcTemplate.queryForObject(
                "select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025' limit 1",
                Integer.class);
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        ensureType("FREE_DISABLED", "FREE", true, null, legalDocId, system);
        ensureType("FREE_MERIT", "FREE", true, null, legalDocId, system);
        ensureType("PRIORITY_IZ_WORKER", "PRIORITY", true, null, legalDocId, system);
        jdbcTemplate.update(
                "update tblEntitlementType set DefaultValidityMonths = 12, RequiresEvidence = true, UpdatedAt = now(), UpdatedBy = ? "
                        + "where EntitlementCode = 'PRIORITY_STUDENT' and (DefaultValidityMonths is null or RequiresEvidence = false)",
                system);
        jdbcTemplate.update(
                "update tblEntitlementType set RequiresEvidence = true, UpdatedAt = now(), UpdatedBy = ? "
                        + "where EntitlementCode in ('FREE_POOR', 'FREE_DISABLED', 'FREE_MERIT', 'PRIORITY_IZ_WORKER') "
                        + "and RequiresEvidence = false",
                system);
    }

    private void ensureType(String code, String clazz, boolean requiresEvidence, Short validityMonths, int legalDocId, UUID system) {
        Boolean exists = jdbcTemplate.queryForObject(
                "select exists(select 1 from tblEntitlementType where EntitlementCode = ?)", Boolean.class, code);
        if (!Boolean.TRUE.equals(exists)) {
            insertType(code, clazz, false, null, null, requiresEvidence, validityMonths, legalDocId, system);
        }
    }

    /** Vietnamese name of a group as NQ 07/2019/NQ-HĐND Điều 2 khoản 3 words it; a code with no name keeps the code. */
    private static String nameOf(String code) {
        return switch (code) {
            case "FREE_ELDERLY" -> "Người cao tuổi";
            case "FREE_CHILD_UNDER6" -> "Trẻ em dưới 6 tuổi";
            case "FREE_POOR" -> "Nhân khẩu thuộc hộ nghèo";
            case "FREE_DISABLED" -> "Người khuyết tật";
            case "FREE_MERIT" -> "Người có công";
            case "PRIORITY_STUDENT" -> "Học sinh, sinh viên";
            case "PRIORITY_IZ_WORKER" -> "Công nhân khu công nghiệp";
            default -> code;
        };
    }

    private void insertType(String code, String clazz, boolean autoDob, Short minAge, Short maxAge,
            boolean requiresEvidence, Short validityMonths, int legalDocId, UUID system) {
        jdbcTemplate.update(
                "insert into tblEntitlementType (EntitlementCode, EntitlementName, EntitlementClass, AutoDerivedFromDob, "
                        + "MinAgeYears, MaxAgeYears, RequiresEvidence, DefaultValidityMonths, LegalDocumentId, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                code, nameOf(code), clazz, autoDob, minAge, maxAge, requiresEvidence, validityMonths, legalDocId, system, system);
    }
}
