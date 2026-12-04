package vn.unipass.service.calculator;

/**
 * Who may see and review a fraud alert (SPECS Q53, Q54, Q72 a). The REGULATOR sees and reviews every alert; any other organization only
 * its own; an alert with no organization is for the REGULATOR alone.
 */
public final class AlertScopeCalculator {

    /** OrganizationType of the regulator (Sở GTVT). Source: docs/database/02-organization-network.md. */
    public static final String REGULATOR = "REGULATOR";

    private AlertScopeCalculator() {
    }

    /** True when the viewer may open the alert. Source: SPECS Q54, Q72 (a). */
    public static boolean canSee(String viewerOrgType, Integer viewerOrgId, Integer alertOrgId) {
        if (REGULATOR.equals(viewerOrgType)) {
            return true;
        }
        return alertOrgId != null && alertOrgId.equals(viewerOrgId);
    }

    /** True when the viewer may confirm or dismiss the alert; the same rule as {@link #canSee} (SPECS Q72 a). */
    public static boolean canReview(String viewerOrgType, Integer viewerOrgId, Integer alertOrgId) {
        return canSee(viewerOrgType, viewerOrgId, alertOrgId);
    }
}
