package vn.unipass.database;

import java.time.Clock;
import java.time.LocalDate;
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

/** Seeds entitlement catalog and fraud model row when empty. Source: docs/database/03 §4.4; UNI-100 Q1 a. */
@Component
@Order(45)
@Slf4j
@ConditionalOnProperty(name = "unipass.seed.entitlement-catalog.enabled", havingValue = "true")
public class EntitlementCatalogSeeder implements ApplicationRunner {

    private final EntitlementTypeRepository entitlementTypeRepository;
    private final JdbcTemplate jdbcTemplate;
    private final SystemLogService systemLogService;
    private final Clock clock;

    public EntitlementCatalogSeeder(EntitlementTypeRepository entitlementTypeRepository, JdbcTemplate jdbcTemplate,
            SystemLogService systemLogService, Clock clock) {
        this.entitlementTypeRepository = entitlementTypeRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.systemLogService = systemLogService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (entitlementTypeRepository.count() > 0) {
            log.info("[EntitlementCatalogSeeder.run] Catalog already present");
            return;
        }
        Integer legalDocId = jdbcTemplate.queryForObject(
                "select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025' limit 1",
                Integer.class);
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        // RequiresEvidence: DOB-derived types false; FREE_POOR / PRIORITY_STUDENT need papers (03 §4.4).
        insertType("FREE_ELDERLY", "FREE", true, (short) 60, null, false, legalDocId, system);
        insertType("FREE_CHILD_UNDER6", "FREE", true, null, (short) 6, false, legalDocId, system);
        insertType("FREE_POOR", "FREE", false, null, null, true, legalDocId, system);
        insertType("PRIORITY_STUDENT", "PRIORITY", false, null, null, true, legalDocId, system);

        Boolean fraudExists = jdbcTemplate.queryForObject(
                "select exists(select 1 from tblAiModelRegistry where ModelCode = 'IMPOSSIBLE_TRAVEL_RULE')", Boolean.class);
        if (!Boolean.TRUE.equals(fraudExists)) {
            jdbcTemplate.update(
                    "insert into tblAiModelRegistry (ModelId, ModelCode, ModelVersion, ModelPurpose, Algorithm, Status, "
                            + "ActivatedAt, CreatedBy, UpdatedBy) values (2, 'IMPOSSIBLE_TRAVEL_RULE', '1.0.0', 'FRAUD', "
                            + "'RULE', 'ACTIVE', now(), ?, ?)",
                    system, system);
        }
        log.info("[EntitlementCatalogSeeder.run] Seeded entitlement types and fraud model");
        systemLogService.log("EntitlementCatalogSeeder", "run", "INFO", "Entitlement catalog seeded");
    }

    private void insertType(String code, String clazz, boolean autoDob, Short minAge, Short maxAge,
            boolean requiresEvidence, int legalDocId, UUID system) {
        jdbcTemplate.update(
                "insert into tblEntitlementType (EntitlementCode, EntitlementName, EntitlementClass, AutoDerivedFromDob, "
                        + "MinAgeYears, MaxAgeYears, RequiresEvidence, LegalDocumentId, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                code, code, clazz, autoDob, minAge, maxAge, requiresEvidence, legalDocId, system, system);
    }
}
