package vn.unipass.clearing.config;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.usecase.SeedStaffAccounts;
import vn.unipass.clearing.application.usecase.StaffSeed;

/** Seeds the eleven staff accounts of srs-01 §3.3 after Flyway has run; data is fixed in code, the password comes from .env. Source: srs-01 §3.3, UP-IAM-17, SPECS P3, P4, Q-A3, Q-A18. */
@Component
public class StaffSeedRunner implements ApplicationRunner {

    /** SYS_ADMIN first, so it can be recorded as the grantor of every other role (UP-IAM-15). Source: P3, PLAN §4. */
    static final List<StaffSeed> SEEDS = List.of(
            new StaffSeed("sysadmin.fmc@unipass.test", "FMC-SYSADMIN",
                    "Quản trị hệ thống – Trung tâm QL&ĐH", "Quản trị hệ thống", "FMC", "SYS_ADMIN"),
            new StaffSeed("clearing.operator.fmc@unipass.test", "FMC-CLEARING-OPERATOR",
                    "Người lập bù trừ – Trung tâm QL&ĐH", "Trung tâm QL&ĐH – lập bù trừ (maker)", "FMC",
                    "CLEARING_OPERATOR"),
            new StaffSeed("clearing.approver.fmc@unipass.test", "FMC-CLEARING-APPROVER",
                    "Người duyệt bước 1 – Trung tâm QL&ĐH", "Trung tâm QL&ĐH – duyệt bước 1", "FMC",
                    "CLEARING_APPROVER"),
            new StaffSeed("support.agent.fmc@unipass.test", "FMC-SUPPORT-AGENT",
                    "Chăm sóc khách hàng – Trung tâm QL&ĐH", "Chăm sóc khách hàng", "FMC", "SUPPORT_AGENT"),
            new StaffSeed("auditor.fmc@unipass.test", "FMC-AUDITOR",
                    "Kiểm toán – Trung tâm QL&ĐH", "Kiểm toán", "FMC", "AUDITOR"),
            new StaffSeed("regulator.approver.sxd@unipass.test", "SXD-REGULATOR-APPROVER",
                    "Người duyệt bước 2 – Sở Xây dựng", "Sở Xây dựng – duyệt bước 2, giám sát", "SXD_HN",
                    "REGULATOR_APPROVER"),
            new StaffSeed("finance.viewer.stc@unipass.test", "STC-FINANCE-VIEWER",
                    "Cán bộ xem trợ giá – Sở Tài chính", "Sở Tài chính – xem trợ giá", "STC_HN", "FINANCE_VIEWER"),
            new StaffSeed("accountant.transerco@unipass.test", "TRANSERCO-ACCOUNTANT",
                    "Kế toán nhà vận hành – Transerco", "Kế toán nhà vận hành", "TRANSERCO", "OPERATOR_ACCOUNTANT"),
            new StaffSeed("staff.transerco@unipass.test", "TRANSERCO-STAFF",
                    "Nhân viên quầy – Transerco", "Nhân viên quầy/ga", "TRANSERCO", "OPERATOR_STAFF"),
            new StaffSeed("accountant.metro@unipass.test", "METRO-ACCOUNTANT",
                    "Kế toán nhà vận hành – Metro", "Kế toán nhà vận hành", "HANOI_METRO", "OPERATOR_ACCOUNTANT"),
            new StaffSeed("staff.metro@unipass.test", "METRO-STAFF",
                    "Nhân viên quầy/ga – Metro", "Nhân viên quầy/ga", "HANOI_METRO", "OPERATOR_STAFF"));

    private final SeedStaffAccounts seedStaffAccounts;
    private final StaffSeedProperties properties;

    /** Wires the seed use case and the password from .env. Source: P4. */
    public StaffSeedRunner(SeedStaffAccounts seedStaffAccounts, StaffSeedProperties properties) {
        this.seedStaffAccounts = seedStaffAccounts;
        this.properties = properties;
    }

    /** Runs the seed once per startup; existing accounts are left as they are. Source: P4. */
    @Override
    public void run(ApplicationArguments args) {
        seedStaffAccounts.seed(SEEDS, properties.staffPassword());
    }
}
