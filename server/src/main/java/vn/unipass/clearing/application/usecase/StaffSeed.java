package vn.unipass.clearing.application.usecase;

/**
 * One staff account to seed at deployment. The role organization is the staff organization unless named apart,
 * which only a rejected grant would do. Source: srs-01 §3.3, SPECS P3, Q-A18, UP-IAM-05.
 */
public record StaffSeed(String email, String staffCode, String fullName, String jobTitle, String organizationCode,
        String roleCode, String roleOrganizationCode) {

    /** A seed whose role is scoped to the staff member's own organization. Source: srs-01 §3.3, Q34. */
    public StaffSeed(String email, String staffCode, String fullName, String jobTitle, String organizationCode,
            String roleCode) {
        this(email, staffCode, fullName, jobTitle, organizationCode, roleCode, organizationCode);
    }
}
