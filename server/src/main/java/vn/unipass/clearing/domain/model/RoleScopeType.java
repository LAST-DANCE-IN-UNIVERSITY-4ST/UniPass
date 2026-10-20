package vn.unipass.clearing.domain.model;

/** Whether a role grant needs an organization. Source: docs/database/01-iam-rbac.md §4.6. */
public enum RoleScopeType {
    GLOBAL,
    ORGANIZATION
}
