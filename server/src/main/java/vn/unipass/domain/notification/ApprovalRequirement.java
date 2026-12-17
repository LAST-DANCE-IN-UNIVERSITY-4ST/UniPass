package vn.unipass.domain.notification;

/** The role and organization type one approval policy line asks for; a null organization type means any. Source: docs/database/08-revenue-clearing.md §4.11. */
public record ApprovalRequirement(String roleCode, String organizationType) {
}
